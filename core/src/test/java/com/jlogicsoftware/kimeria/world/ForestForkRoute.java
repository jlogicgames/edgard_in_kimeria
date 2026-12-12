package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;

import java.util.Set;

/**
 * The mastered route of {@code forest-fork} (#856, reworked for #975, D271), with the ordinary controls, one frame at a time, no ammunition and no stone
 * carried: strike the low bat with the sword, then four jumps in a row with no flat floor between them (the first thorn root, the
 * leg-hold, the second thorn root, and up onto the one-way shelf in front of the gate snail, whose gob flies under him), walk off the shelf's
 * end, jump the pit, step back by the burl so the magpie spends its cone behind him, cross in the burl's calm inside the bird's
 * reload, standing while a cone's shadow lies ahead, jump the second pit (never onto a lip the cone falls on), stand at the blade's
 * length from the committed spider and strike as it leaps (D170), walk under the falling stone, strike the red mob, step back from
 * the flying beetle while a cone falls ahead, and walk past it to the exit. It never climbs to the decoy's ledge. World Y grows
 * downward; the take-offs are measured from the room's left edge.
 */
final class ForestForkRoute {
    /** Hero frame x (from the room's left edge) of the take-offs over the first thorn root, the leg-hold, the second thorn root and onto the shelf: each lands within 32 px of the next take-off (D271). */
    static final float ROOT1_JUMP = 200, LEG_JUMP = 328, ROOT2_JUMP = 456, SHELF_JUMP = 585;
    /** The gap (body edge to body edge) at which the committed spider is struck: 26 to 45 px win (see {@code Forest1SpiderTest}). */
    static final float SWORD_GAP = 60;
    /** The committed spider is swung at when its wind-up has this much left, so the blade is out as it arrives. */
    static final float STRIKE_AT_SECONDS = .15f;

    /** The low bat is struck from this near, body edge to body edge. */
    static final float BAT_GAP = 9;
    /** The red mob is struck from this near; he stands this far short of the open teeth, and of the burl until its calm has time to cross. */
    static final float MOB_GAP = 13, TEETH_WAIT = 16, BURL_WAIT = 28, CROSS_BY = 1.9f;
    /** A gob coming from behind is jumped when it is this close. */
    static final float GOB_BEHIND = 30;

    /** The take-offs (the body's right edge) over the two pits. */
    static final float PIT1_JUMP = 794, PIT2_JUMP = 1130, LIP1 = 864, LIP2 = 1200, STONE_PAST = 1250, BEETLE = 1306, BEETLE_NEAR = 1348, BEETLE_PAST = 1450;
    /** The burl's clock while he steps back to spend the cone: the reload then covers the whole calm. */
    static final float SPEND_FROM = 1.3f, SPEND_BY = .4f, RELOAD_LEFT = .3f, BOUNCE_FEET = 262, HOP_RUN_UP = 58, BOUNCE_RUN_UP = 46, LIP_RELOAD = .22f, SPEND_AFTER = 984, GOB_END = 974, SOON = .4f, SPIDER_LANDING = 56;
    /** He stands for a shadow this near ahead, once it has lain for this many frames. */
    static final float SHADOW_AHEAD = 44, SHADOW_CROSS = 110, FAR_SHADOW_AHEAD = 30;
    static final int SHADOW_FRAMES = 10, SETTLE_FRAMES = 20; // and the chips of a burst cone fly for a moment

    /** The wrong answers: a hero with no eye for the magpie, and one who does not wait for the burl. */
    boolean watchesBird = true, waitsForCalm = true;
    /** The wrong answer to the leg-hold: he does not jump it but walks on into its open jaws. */
    boolean jumpsTheTeeth = true;

    private final float roomX;
    private final Snail snail;
    private final Spider spider;
    private Bat bat;
    private RedMob mob;
    private LegHold legHold;
    private EmberFissure burl;
    private Magpie bird;
    private int shadow;
    private float lastFeet;
    private final Rectangle scratch = new Rectangle();
    private boolean root1, leg, root2, shelf, gob, crossed, leaps, back, retreats;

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
            if (o instanceof Magpie found) bird = found;
        }
        snail = s;
        spider = p;
    }

    /** Adds this frame's keys to {@code held} and {@code pressed}; the caller clears both every frame. */
    void drive(Level level, Set<Integer> held, Set<Integer> pressed) {
        float x = level.player.position.x - roomX;
        boolean ground = level.player.isOnGround();
        Rectangle me = level.player.hitboxBounds();
        float front = me.x + me.width, feet = me.y + me.height, before = lastFeet;
        lastFeet = feet;
        if (!watchesBird) bird = null;
        if (bird != null) shadow = bird.shadowOn() ? Math.max(shadow, 0) + 1 : shadow > 0 ? -SETTLE_FRAMES : Math.min(shadow + 1, 0);
        if (mob != null && !mob.isDefeated() && ground && within(me, mob.hitboxBounds(), MOB_GAP) && !level.player.isSwinging()) pressed.add(Input.Keys.K);
        // He stands at the blade's length from the committed spider until it is dead, and the swing is timed on the leap: with the
        // longer-warnings assist its wind-up is longer, and a swing at its start would be over too soon.
        if (spider != null && !spider.isDefeated() && spider.isCommitted() && withinGap(level)) {
            if (!level.player.isSwinging() && spider.warningRemaining() <= STRIKE_AT_SECONDS) pressed.add(Input.Keys.K);
            if (ground) return;
        }
        if (ground && gobBehind(me)) { jump(held, pressed); leaps = runUp(front, PIT1_JUMP, HOP_RUN_UP) || runUp(front, PIT2_JUMP, HOP_RUN_UP); if (leaps) held.add(Input.Keys.D); return; } // the passed snail turned and spat after him
        if (bat != null && !bat.isDefeated() && ground && !level.player.isSwinging() && within(me, bat.hitboxBounds(), BAT_GAP)) pressed.add(Input.Keys.K);
        if (ground && crossed && nearlyReady(front)) return; // nearly ready: he waits to draw it
        if (ground && spends(front)) { held.add(Input.Keys.A); return; }
        if (ground && shadow >= SHADOW_FRAMES && bird.spotX() > front && front > roomX + (retreats ? BEETLE : BEETLE_NEAR) && front < roomX + BEETLE_PAST) { retreats = true; held.add(Input.Keys.A); return; } // no stop within the beetle's reach: he steps back
        if (ground && retreats && shadow != 0) return;
        retreats = false;
        if ((ground || overLip(front)) && coneAhead(me)) return; // over the far lip he lets go, and lands short of the cone
        if (waitsForBurl(front)) return; // the burl is waited for in the air too: a jump never carries him in
        if (back && bird.state() != Magpie.State.AIM) back = false;
        if (ground && bird != null && (back || over(front, PIT2_JUMP))) { // a cone for the lip, or a bird about to throw one there: he waits, or steps back and draws it
            if (bird.state() == Magpie.State.AIM) { back = true; held.add(Input.Keys.A); return; }
            if (shadow != 0 && bird.spotX() > front - 4 || bird.state() == Magpie.State.RELOAD && bird.reloadLeft() < LIP_RELOAD) return;
        }
        if (!ground && feet < before && feet > BOUNCE_FEET && (runUp(front, PIT1_JUMP, BOUNCE_RUN_UP) || runUp(front, PIT2_JUMP, BOUNCE_RUN_UP))) leaps = true; // a bounce close to the pit is the leap over it
        if (ground && feet >= before) leaps = false;
        else if (!leaps && (atLip(front, PIT1_JUMP) || atLip(front, PIT2_JUMP))) { // a hop over a gob never carries him into a pit; a bounce off a body at the lip does carry him over
            if (feet < before && feet > BOUNCE_FEET && shadow <= 0) leaps = true;
            else return;
        }
        if (!ground && crossed && spider != null && !spider.isDefeated() && spider.hitboxBounds().x - front > 0 && spider.hitboxBounds().x - front < SPIDER_LANDING) return; // a hop over a gob never lands him by the spider
        held.add(Input.Keys.D);
        if (ground && !root1 && x >= ROOT1_JUMP) { jump(held, pressed); root1 = true; }
        else if (ground && root1 && !leg && x >= LEG_JUMP) { if (jumpsTheTeeth) jump(held, pressed); leg = true; }
        else if (ground && leg && !root2 && x >= ROOT2_JUMP) { jump(held, pressed); root2 = true; }
        else if (ground && root2 && !shelf && x >= SHELF_JUMP) { jump(held, pressed); shelf = true; gob = true; }
        else if (ground && (over(front, PIT1_JUMP) || over(front, PIT2_JUMP))) { jump(held, pressed); leaps = true; }
        else if (ground && root2 && !gob && snail != null && !snail.isDefeated() && snail.getX() > front - 20 && snail.getState() == Snail.State.WINDUP) { jump(held, pressed); gob = true; }
    }

    private boolean gobBehind(Rectangle me) {
        if (snail == null || !snail.isBreakable() || me.x > roomX + GOB_END) return false;
        float gap = me.x - (snail.breakableInto(scratch).x + scratch.width);
        return gap >= 0 && gap <= GOB_BEHIND;
    }

    private boolean over(float front, float takeOff) { return front >= roomX + takeOff && front < roomX + takeOff + 18; }

    private boolean runUp(float front, float takeOff, float within) { return front >= roomX + takeOff - within && front < roomX + takeOff; }

    private boolean atLip(float front, float takeOff) { return front >= roomX + takeOff - 4 && front < roomX + takeOff + 18; }

    private boolean overLip(float front) { float at = front - roomX; return at > LIP1 && at < PIT2_JUMP || at > LIP2 && at < LIP2 + 120; }

    private boolean nearlyReady(float front) {
        if (bird == null || bird.state() != Magpie.State.RELOAD || bird.reloadLeft() >= SOON) return false;
        float at = front - roomX;
        return at > SPEND_AFTER && at < PIT2_JUMP - 48 && spider != null && spider.isDefeated() || at > STONE_PAST + 8 && at < BEETLE_NEAR;
    }

    /** True while he steps back short of the burl, so that the watching magpie commits to a spot behind him. */
    private boolean spends(float front) {
        if (bird == null) return false;
        if (bird.state() == Magpie.State.AIM && front > roomX + STONE_PAST + 8 && front < roomX + BEETLE_NEAR) return true; // past the stone too
        if (crossed) return bird.state() == Magpie.State.AIM && spider != null && spider.isDefeated() && front > roomX + SPEND_AFTER && front < roomX + PIT2_JUMP; // and again when the spider lies and the bird is ready
        if (front < burl.columnInto(scratch).x - BURL_WAIT - 24) return false;
        float t = burl.cycleTime();
        return bird.state() == Magpie.State.AIM && (t >= SPEND_FROM || t <= SPEND_BY);
    }

    /** True while a cone's shadow lies just ahead. */
    private boolean coneAhead(Rectangle me) {
        float at = me.x + me.width - roomX;
        if (at > LIP2 && at < STONE_PAST || at > BEETLE_PAST) return false; // under the stone and by the beetle he never stops
        return (shadow >= SHADOW_FRAMES || shadow < 0) && bird.spotX() > me.x + me.width + 2 && bird.spotX() < me.x + me.width + (at < LIP2 ? SHADOW_AHEAD : FAR_SHADOW_AHEAD);
    }

    /** True while he stands short of the burl until its calm has time to cross. */
    private boolean waitsForBurl(float front) {
        if (burl == null || !waitsForCalm || crossed || front < burl.columnInto(scratch).x - BURL_WAIT) return false;
        crossed = burl.currentPhase() == EmberFissure.Phase.CALM && burl.cycleTime() <= CROSS_BY && (bird == null || (bird.reloadLeft() > RELOAD_LEFT || bird.state() == Magpie.State.WINDUP) && (shadow == 0 || bird.spotX() < front || bird.spotX() > front + SHADOW_CROSS));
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
