package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;

import java.util.Set;

/**
 * The scripted heroes of {@code forest-canopy} (#947) with the ordinary controls and no charge. Both end alike: over the exploding root, then
 * a stop short of the shards of the stone that strikes ahead, out of the root's blast, until it has landed. The mastered one keeps to the
 * floor; the one after the coin climbs the branches and the three rotten logs, takes the coin on its perch, waits there for the bat
 * below to fly off and steps off on the far side. World Y grows downward; x are room-relative, of the body's left edge.
 */
final class ForestCanopyRoute {
    static final float ROOM_X = RoomEdge.x("forest-2", "forest-canopy"), FLOOR = 304;
    /** The take-offs of the climb: the floor before the first branch (x 208, top 240), then the right ends of that branch, of the log (x 288, top 224), of the second branch (x 368, top 176), of the two new logs (x 456, top 160; x 544, top 144). */
    private static final float[] CLIMB = {138, 188, 228, 308, 388, 476, 564}, TOPS = {FLOOR, 288, 240, 224, 176, 160, 144};
    /** On the perch (its top y 128, its right end x 672) he waits until the bat under its far side (x 690 to 770, y 192) has flown right past this x, and steps off behind it. */
    private static final float BAT_FROM = 722, PERCH = 128, PERCH_WAIT = 660;
    private static final float FUNGUS_JUMP = 338, ROOT_JUMP = 1188;
    /** The low swarm on the first new stretch (#1105, D303): its line begins at x 856, he waits with his right edge 22 px short of it and jumps it head
     * on when it comes within 34 to 64 px of him; the two thorn roots on the second (x 1056 and 1072), which he leaps from 26 px short of the first. */
    static final float SWARM = 856, ROOTS = 1056;
    private static final float SWARM_WAIT = SWARM - 22, SWARM_NEAR = 34, SWARM_FAR = 64, ROOTS_TAKE_OFF = ROOTS - 26;
    /** The left edge he lands at after each of those jumps: the middle of the next support. */
    private static final float[] LANDINGS = {217, 217, 297, 377, 465, 553, 649};

    private final boolean coin;
    private final boolean[] jumped = new boolean[CLIMB.length];
    private boolean hurdled, fungusJumped, rootJumped, swinging;
    private float landing = Float.MAX_VALUE, batBefore = Float.NaN;

    ForestCanopyRoute(boolean coin) { this(coin, Float.NaN); }

    /** The same hero, who leaves out his answer to the swarm or the roots whose x is {@code skip} ({@link #SWARM}, {@link #ROOTS}; NaN: none). */
    ForestCanopyRoute(boolean coin, float skip) { this.coin = coin; swarmJumped = skip == SWARM; rootsJumped = skip == ROOTS; }

    private boolean swarmJumped, rootsJumped;
    private float swarmBefore = Float.NaN;

    private static MosquitoSwarm swarm(Level level) {
        for (var o : level.objects) if (o instanceof MosquitoSwarm s) return s;
        return null;
    }

    private static Bat bat(Level level) {
        for (var o : level.objects) if (o instanceof Bat b) return b;
        return null;
    }

    private static void jump(Set<Integer> held, Set<Integer> pressed) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }

    /** Adds this frame's keys; the caller clears both sets every frame. */
    void drive(Level level, Set<Integer> held, Set<Integer> pressed) {
        Rectangle b = level.player.hitboxBounds();
        float x = b.x - ROOM_X, feet = b.y + b.height;
        boolean ground = level.player.isOnGround();
        Bat bat = bat(level);
        boolean batRight = bat != null && bat.getX() > batBefore;
        if (bat != null) batBefore = bat.getX();
        if (ground && feet > FLOOR - 1) landing = Float.MAX_VALUE;
        boolean ahead = false;
        for (var o : level.objects) if (o instanceof Enemy<?> e && !e.isDefeated()) {
            Rectangle it = e.hitboxBounds();
            if (ground && it.x >= b.x && it.x - (b.x + b.width) < 18 && it.y < feet && it.y + it.height > b.y) ahead = true;
        }
        if (ahead && !swinging) pressed.add(Input.Keys.K);
        swinging = ahead;
        if (ScriptedAnswers.shardsAhead(level)) return;
        if (coin && ground && Math.abs(feet - PERCH) < 1 && x >= PERCH_WAIT && bat != null && !bat.isDefeated() && (!batRight || bat.getX() - ROOM_X < BAT_FROM)) return;
        if (!hurdled && ground && x >= 20 && feet > FLOOR - 1) { jump(held, pressed); hurdled = true; } // the block at x 80-112 (D271): the first jump, landing short of the RedMob
        for (int i = 0; i < (coin ? CLIMB.length : 1); i++) if (ground && !jumped[i] && Math.abs(feet - TOPS[i]) < 1 && x >= CLIMB[i] - 1) {
            jump(held, pressed);
            jumped[i] = true;
            landing = LANDINGS[i];
        }
        MosquitoSwarm cloud = swarm(level);
        boolean coming = cloud != null && cloud.getX() < swarmBefore;
        if (cloud != null) swarmBefore = cloud.getX();
        if (cloud == null) swarmJumped = true;
        if (!swarmJumped && ground && feet > FLOOR - 1 && x + b.width >= SWARM_WAIT) {
            float gap = cloud.getX() - ROOM_X - (x + b.width);
            if (!(coming && gap >= SWARM_NEAR && gap <= SWARM_FAR)) return; // he stands short of its line until it comes
            jump(held, pressed); swarmJumped = true;
        }
        if (!rootsJumped && ground && feet > FLOOR - 1 && x + b.width >= ROOTS_TAKE_OFF) { jump(held, pressed); rootsJumped = true; }
        if (ground || !coin || x < landing) held.add(Input.Keys.D); // in the air he steers for the middle of the next support
        if (!coin && !fungusJumped && x >= FUNGUS_JUMP && ground) { jump(held, pressed); fungusJumped = true; }
        if (!rootJumped && x >= ROOT_JUMP && ground && feet > FLOOR - 4) { jump(held, pressed); rootJumped = true; landing = Float.MAX_VALUE; }
    }
}
