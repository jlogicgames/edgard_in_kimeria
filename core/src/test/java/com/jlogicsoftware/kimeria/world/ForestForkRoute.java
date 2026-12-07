package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;

import java.util.Set;

/**
 * The mastered route of {@code forest-fork} (#856), with the ordinary controls, one frame at a time, no ammunition and no stone
 * carried: strike the low bat with the sword, jump the first thorn root, let the leg-hold snap empty and walk over it, jump the
 * second root (a take-off that also lands clear of the snail's line), jump the snail's gob as soon as it rears (and again if the
 * passed snail spits after him), wait for the burl's calm, stand at the blade's length from the committed spider and strike as it
 * leaps (D170), walk under the falling stone, strike the red mob and walk past the flying beetle to the exit. It never climbs to
 * the decoy's ledge. World Y grows downward; the take-offs are measured from the room's left edge.
 */
final class ForestForkRoute {
    /** Hero frame x (from the room's left edge) of the take-offs over the first and the second thorn root (a window of 190 to 240 and of 476 to 536). */
    static final float ROOT1_JUMP = 200, ROOT2_JUMP = 500;
    /** The gap (body edge to body edge) at which the committed spider is struck: 26 to 45 px win (see {@code Forest1SpiderTest}). */
    static final float SWORD_GAP = 30;
    /** The committed spider is swung at when its wind-up has this much left, so the blade is out as it arrives. */
    static final float STRIKE_AT_SECONDS = .15f;

    /** The low bat is struck from this near, body edge to body edge. */
    static final float BAT_GAP = 24;
    /** The red mob is struck from this near; he stands this far short of the open teeth, and of the burl until its calm has time to cross. */
    static final float MOB_GAP = 18, TEETH_WAIT = 16, BURL_WAIT = 28, CROSS_BY = 1.3f;
    /** A gob coming from behind is jumped when it is this close. */
    static final float GOB_BEHIND = 30;

    private final float roomX;
    private final Snail snail;
    private final Spider spider;
    private Bat bat;
    private RedMob mob;
    private LegHold legHold;
    private EmberFissure burl;
    private final Rectangle scratch = new Rectangle();
    private boolean root1, root2, gob, swung, crossed;

    ForestForkRoute(Level level) {
        roomX = level.currentRoomBounds().x;
        Snail s = null;
        Spider p = null;
        for (var o : level.objects) {
            if (o instanceof Snail found) s = found;
            if (o instanceof Spider found) p = found;
            if (o instanceof Bat found) bat = found;
            if (o instanceof RedMob found) mob = found;
            if (o instanceof LegHold found) legHold = found;
            if (o instanceof EmberFissure found) burl = found;
        }
        snail = s;
        spider = p;
    }

    /** Adds this frame's keys to {@code held} and {@code pressed}; the caller clears both every frame. */
    void drive(Level level, Set<Integer> held, Set<Integer> pressed) {
        float x = level.player.position.x - roomX;
        boolean ground = level.player.isOnGround();
        Rectangle me = level.player.hitboxBounds();
        float front = me.x + me.width;
        if (mob != null && !mob.isDefeated() && ground && within(me, mob.hitboxBounds(), MOB_GAP) && !level.player.isSwinging()) pressed.add(Input.Keys.K);
        // He stands at the blade's length from the committed spider until it is dead, and the swing is timed on the leap: with the
        // longer-warnings assist its wind-up is longer, and a swing at its start would be over too soon.
        if (spider != null && !spider.isDefeated() && spider.isCommitted() && withinGap(level)) {
            if (!swung && spider.warningRemaining() <= STRIKE_AT_SECONDS) { pressed.add(Input.Keys.K); swung = true; }
            if (ground) return;
        }
        if (ground && gobBehind(me)) { jump(held, pressed); return; } // the passed snail turned and spat after him
        if (bat != null && !bat.isDefeated() && ground && !level.player.isSwinging() && within(me, bat.hitboxBounds(), BAT_GAP)) pressed.add(Input.Keys.K);
        if (ground && waitsForTeeth(front) || waitsForBurl(front)) return; // the burl is waited for in the air too: a jump never carries him in
        held.add(Input.Keys.D);
        if (ground && !root1 && x >= ROOT1_JUMP) { jump(held, pressed); root1 = true; }
        else if (ground && root1 && !root2 && x >= ROOT2_JUMP) { jump(held, pressed); root2 = true; }
        else if (ground && root2 && !gob && snail != null && !snail.isDefeated() && snail.getState() == Snail.State.WINDUP) { jump(held, pressed); gob = true; }
    }

    private boolean gobBehind(Rectangle me) {
        if (snail == null || !snail.isBreakable()) return false;
        float gap = me.x - (snail.breakableInto(scratch).x + scratch.width);
        return gap >= 0 && gap <= GOB_BEHIND;
    }

    /** True while he stands short of the open jaws and they are not yet shut (D128): they snap empty and he walks over them. */
    private boolean waitsForTeeth(float front) {
        if (legHold == null || legHold.phase() == LegHold.Phase.SHUT) return false;
        float teeth = legHold.openBoxInto(scratch).x;
        return front < teeth && front > teeth - TEETH_WAIT;
    }

    /** True while he stands short of the burl until its calm has time to cross. */
    private boolean waitsForBurl(float front) {
        if (burl == null || crossed || front < burl.columnInto(scratch).x - BURL_WAIT) return false;
        crossed = burl.currentPhase() == EmberFissure.Phase.CALM && burl.cycleTime() <= CROSS_BY;
        return !crossed;
    }

    private static boolean within(Rectangle me, Rectangle other, float gap) {
        return other.x >= me.x && other.x - (me.x + me.width) < gap;
    }

    private static void jump(Set<Integer> held, Set<Integer> pressed) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }

    private boolean withinGap(Level level) {
        Rectangle e = spider.hitboxBounds(), me = level.player.hitboxBounds();
        return e.x >= me.x && e.x - (me.x + me.width) < SWORD_GAP;
    }
}
