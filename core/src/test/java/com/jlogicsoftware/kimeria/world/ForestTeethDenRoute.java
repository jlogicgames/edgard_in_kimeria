package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The learned escape of {@code forest-teeth-den} (#995, D306) played with the ordinary controls, looking at the wolves as a player does: off the landing ledge, to a lookout
 * short of each wolf's range, where he stands until the wolf has seen him; then to the station 56 px from its range, where the wolf comes to him, the sword out at its wind-up
 * and again as it recovers (as {@code ForestWolfrunTest} does); on to the next wolf, and after the fifth the two platforms (the page lies on the first) and the portal. The hero
 * looks and acts, so the recorded run replays as fixed keys in the sweep. World Y grows downward; every x is room x.
 */
final class ForestTeethDenRoute {
    /** Where each wolf's range starts, left to right (the map's): the next wolf's jaws reach him from there, so he fights each wolf from its own end. */
    static final float[] LOWS = {284, 448, 612, 776, 940};
    /** The take-offs (his right edge) of the climb: onto the first platform from the floor, onto the second from the first. */
    static final float[] TAKEOFFS = {1096, 1140};
    /** His front edge this far short of a wolf's range start when he stands for it: inside its 72 px commit reach, beyond the next wolf's. */
    static final float STATION = 56;
    /** His front edge this far short of the range start while he waits to be seen: outside the commit reach, so the wolf only bays at its end. */
    static final float LOOKOUT = 90;
    /** Frames he waits at a lookout before he steps up to the station. */
    static final int IDLE = 300;
    /** He stands for a wolf that has noticed him once its jaws are this near his front edge (px). */
    static final float STAND_GAP = 100;
    /** The blade is out 0.2 s after the press: the swing goes at the wind-up with this much left (s). */
    private static final float STRIKE_AT_SECONDS = .35f;
    /** The sword reaches a recovering wolf from this near (px, body edge to body edge). */
    private static final float STRIKE_GAP = 16;

    private final List<Wolf> wolves = new ArrayList<>();
    private final float roomX;
    private int nextJump, idle, waitingFor = -1;
    private boolean heldJump, pending;

    ForestTeethDenRoute(Level level) {
        roomX = level.ground.bounds().x;
        for (var o : level.objects) if (o instanceof Wolf w) wolves.add(w);
        wolves.sort((a, b) -> Float.compare(a.position.x, b.position.x));
    }

    private static float right(Rectangle b) { return b.x + b.width; }

    /** The front edge he goes to for the first live wolf: its lookout, then, after {@link #IDLE} frames there, its station. */
    private float station() {
        for (int i = 0; i < wolves.size(); i++) if (!wolves.get(i).isDefeated()) {
            if (waitingFor != i) { waitingFor = i; idle = 0; }
            return roomX + LOWS[i] - (idle >= IDLE ? STATION : LOOKOUT);
        }
        return Float.MAX_VALUE;
    }

    /** The nearest live wolf ahead of him (or just behind his front edge), null when none lives. */
    private Wolf nearest(Level level) {
        Rectangle me = level.player.hitboxBounds();
        Wolf best = null;
        for (Wolf w : wolves) if (!w.isDefeated() && right(w.hitboxBounds()) > me.x && (best == null || w.hitboxBounds().x < best.hitboxBounds().x)) best = w;
        return best;
    }

    /** True while a wolf holds his keys: he stands for it, or walks up to it as it recovers. */
    private boolean fights(Wolf wolf, Level level, Set<Integer> held, Set<Integer> pressed) {
        if (wolf == null) return false;
        Rectangle me = level.player.hitboxBounds(), body = wolf.hitboxBounds();
        float gap = body.x - right(me);
        if (gap > 190 || gap < -20) return false;
        Wolf.State s = wolf.state();
        boolean engaged = s == Wolf.State.WINDUP || s == Wolf.State.LUNGE || s == Wolf.State.BITE || s == Wolf.State.FLINCH || s == Wolf.State.HOP || s == Wolf.State.RECOVER || s == Wolf.State.HOLD;
        if (!engaged) {
            if (level.player.isOnGround() && gap < STRIKE_GAP) pressed.add(Input.Keys.K);
            return s != Wolf.State.TROT && s != Wolf.State.SNIFF && s != Wolf.State.BAY && gap <= STAND_GAP;
        }
        if (!level.player.isOnGround() || level.player.isSwinging()) return true;
        boolean recovering = s == Wolf.State.RECOVER || s == Wolf.State.HOLD;
        if (s == Wolf.State.WINDUP && wolf.warningRemaining() <= STRIKE_AT_SECONDS || recovering && gap <= STRIKE_GAP) pressed.add(Input.Keys.K);
        else if (recovering) held.add(Input.Keys.D);
        return true;
    }

    /** Adds this frame's keys; the caller clears both sets every frame. */
    void drive(Level level, Set<Integer> held, Set<Integer> pressed) {
        Rectangle me = level.player.hitboxBounds();
        if (fights(nearest(level), level, held, pressed)) { if (pressed.contains(Input.Keys.K)) held.add(Input.Keys.K); return; }
        if (right(me) >= station() && level.player.isOnGround() && me.y + me.height > 300) { idle++; return; }
        held.add(Input.Keys.D);
        if (nextJump < TAKEOFFS.length && level.player.isOnGround() && right(me) >= roomX + TAKEOFFS[nextJump] && (nextJump == 0 || me.y + me.height <= 242)) {
            if (!heldJump) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); pending = true; }   // a press needs the key let go first
        } else if (!level.player.isOnGround()) {
            held.add(Input.Keys.J);
            if (pending) { nextJump++; pending = false; }
        }
        heldJump = held.contains(Input.Keys.J);
    }
}
