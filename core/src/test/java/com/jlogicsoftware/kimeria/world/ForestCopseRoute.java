package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The mastered route of {@code forest-copse} (#855, D205) with the ordinary controls, one frame at a time, with no ammunition and
 * never entering the decoy: jump the first thorn root, walk into the nook under the one-way platform (the flying beetle above it
 * cannot dive through), wait there until the burl's calm has time to cross and cross while the beetle's dive points at where he
 * stood, walk on under the falling stone, jump the snail's gob, answer the wolf (the sword at its wind-up or in its recovery, or
 * a bounce off the snail that carries him over its lunge), wait short of the rising swarm until it is high and walk under it, rush
 * the spider with the sword once it commits, jump the second thorn root, wait short of the second burl's calm and cross it, jump
 * the leg-hold and walk to the exit. Shared by {@code ForestCopseTest} and {@code RoomReplayTest} (D19 time). World Y grows
 * downward; every x is a map x.
 */
final class ForestCopseRoute {
    /** The hero's frame x at the take-off over the first three thorn roots and over the two behind the pit. Every x below is measured from the room's left edge (#977); the route adds it. */
    static final float ROOT_A_JUMP = 122f, ROOT_B_JUMP = 1297f;
    /** The nook under the one-way platform (x 7200-7264): where the body's right edge stops to wait for the first burl. */
    static final float NOOK_WAIT = 432f;
    /** The open-ground waiting place of a hero who does not use the nook: 98 px short of it, inside the flying beetle's hearing and its dive's reach. */
    static final float OPEN_WAIT = 304f;
    /** A burl is crossed this early in its cycle (the jet starts at 2.5 s with either warning length, and the crossing takes 0.4 s): the cycle time at or under which he goes. */
    static final float CROSS_BY = 1.9f;
    /** Where he waits short of the swarm (its column's left edge is about 7880) and the swarm's top at or above which he walks under it. */
    static final float SWARM_WAIT = 1044f, SWARM_HIGH_ENOUGH = 256f;
    /** The pit past the spider (x 8064-8112): where the body's right edge takes off, and where he lets go in the air to land short of the root. */
    static final float PIT_JUMP = 1218f, PIT_LAND = 1312f;
    /** The 16 px step under the decoy's ledge (its face at x 8288 since #975, D271: the pit, the second root and the step are one chain of jumps): where the body's right edge takes off. */
    static final float STEP_JUMP = 1458f;
    /** The second burl: the body's right edge waits here, 28 px short of its column. */
    static final float BURL_B_WAIT = 1696f;

    /** The gap (body edge to body edge) at which the committed spider and the passed snail are struck, and the wolf in its recovery. */
    static final float SPIDER_GAP = 30, SNAIL_GAP = 18, WOLF_GAP = 16;
    /** A wolf's wind-up with this much left is swung at now (the blade is out 0.2 s after the press). */
    static final float WOLF_STRIKE_SECONDS = .35f;
    /** The gob is jumped when it is this close ahead; the leg-hold's teeth when they are this close. */
    static final float GOB_JUMP_GAP = 40, TEETH_JUMP_GAP = 24;

    private final List<EmberFissure> burls = new ArrayList<>();
    private MosquitoSwarm swarm;
    private Wolf wolf;
    private Spider spider;
    private Snail snail;
    private LegHold legHold;
    private final Rectangle scratch = new Rectangle();
    private boolean rootA, rootB, pit, step, passingSwarm, crossedA, crossedB, jumpedTeeth;
    /** He does not jump the first thorn roots ({@code first}), or the two behind the pit (never the route). */
    ForestCopseRoute leavesOutRoots(boolean first) { if (first) rootA = true; else rootB = true; return this; }

    private float swarmBefore = Float.NaN;
    private final float nookWait;
    private final boolean shards;

    ForestCopseRoute(Level level) { this(level, true); }

    /** {@code sheltered}: wait for the first burl under the one-way platform (the mastered way), else on open ground short of it. */
    ForestCopseRoute(Level level, boolean sheltered) { this(level, sheltered, true); }

    /** {@code shards}: stop short of the shards of the stone that strikes ahead (the right answer), else run on. */
    ForestCopseRoute(Level level, boolean sheltered, boolean shards) {
        this.shards = shards;
        nookWait = level.ground.bounds().x + (sheltered ? NOOK_WAIT : OPEN_WAIT);
        for (var o : level.objects) {
            if (o instanceof EmberFissure f) burls.add(f);
            if (o instanceof MosquitoSwarm s) swarm = s;
            if (o instanceof Wolf found) wolf = found;
            if (o instanceof Spider found) spider = found;
            if (o instanceof Snail found) snail = found;
            if (o instanceof LegHold found) legHold = found;
        }
        burls.sort((a, b) -> Float.compare(((com.jlogicsoftware.kimeria.entity.Entity) a).position.x, ((com.jlogicsoftware.kimeria.entity.Entity) b).position.x));
    }

    private static boolean alive(MosquitoSwarm s) { return s != null && !s.isRemoved() && !s.isDefeated(); }

    private boolean calmEnough(EmberFissure burl) {
        return burl.cycleTime() <= CROSS_BY;
    }

    /** Adds this frame's keys to {@code held} (and {@code pressed} for a jump); the caller clears both every frame. */
    void drive(Level level, Set<Integer> held, Set<Integer> pressed) {
        Rectangle b = level.player.hitboxBounds();
        float front = b.x + b.width, x = level.player.position.x, left = level.ground.bounds().x;
        boolean ground = level.player.isOnGround();
        boolean rising = alive(swarm) && swarm.position.y < swarmBefore;
        if (alive(swarm)) swarmBefore = swarm.position.y;
        if (wolf != null && !wolf.isDefeated() && fightsWolf(level, held, pressed)) return;
        if (ground && gobAhead(b)) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); return; } // jumped also while he waits
        if (!crossedA && front >= nookWait && ground) {
            if (!calmEnough(burls.get(0))) return; // wait under the platform
            crossedA = true;
        }
        if (alive(swarm) && !passingSwarm && front >= left + SWARM_WAIT) {
            if (!(rising && swarm.position.y <= SWARM_HIGH_ENOUGH)) return; // wait until it is high and still going up
            passingSwarm = true;
        }
        if (!crossedB && front >= left + BURL_B_WAIT && ground) {
            if (!calmEnough(burls.get(1))) return;
            crossedB = true;
        }
        if (shards && ground && step && ScriptedAnswers.shardsAhead(level)) return; // the stone that strikes ahead: stop short of its shards until it lands
        if (!ground && pit && !rootB && front >= left + PIT_LAND && front < left + PIT_LAND + 60) return; // come down short of the root's take-off
        held.add(Input.Keys.D);
        if (!pit && ground && front >= left + PIT_JUMP) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); pit = true; }
        if (!step && ground && front >= left + STEP_JUMP) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); step = true; }
        if (!rootA && x >= left + ROOT_A_JUMP && ground) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); rootA = true; }
        if (!rootB && x >= left + ROOT_B_JUMP && ground) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); rootB = true; }
        if (ground && !jumpedTeeth && legHold != null && legHold.openBoxInto(scratch).x - front <= TEETH_JUMP_GAP && crossedB) {
            held.add(Input.Keys.J); pressed.add(Input.Keys.J); jumpedTeeth = true;
        }
        if (ground && (spider != null && !spider.isDefeated() && spider.isCommitted() && within(b, spider.hitboxBounds(), SPIDER_GAP)
            || snail != null && !snail.isDefeated() && within(b, snail.hitboxBounds(), SNAIL_GAP))) pressed.add(Input.Keys.K);
    }

    /**
     * The wolf with the sword (D115, D158): swing at its wind-up (without the assist it hops back and recovers; with it the blade
     * meets the lunge), then step in while it recovers and strike. True while the wolf holds the hero's keys this frame.
     */
    private boolean fightsWolf(Level level, Set<Integer> held, Set<Integer> pressed) {
        Wolf.State state = wolf.state();
        Rectangle me = level.player.hitboxBounds(), body = wolf.hitboxBounds();
        float gap = body.x - (me.x + me.width);
        boolean coming = state == Wolf.State.WINDUP && wolf.warningRemaining() <= WOLF_STRIKE_SECONDS;
        boolean engaged = state == Wolf.State.WINDUP || state == Wolf.State.LUNGE || state == Wolf.State.BITE || state == Wolf.State.FLINCH
            || state == Wolf.State.HOP || state == Wolf.State.RECOVER || state == Wolf.State.HOLD;
        if (!engaged) {
            // Caught up with it from behind, or met head on before it has wound up: the blade, if it is just ahead.
            if (level.player.isOnGround() && within(me, body, WOLF_GAP)) pressed.add(Input.Keys.K);
            return false;
        }
        if (!level.player.isOnGround()) return false; // a jump or a bounce under way: keep going
        if (level.player.isSwinging()) return true;
        if (coming || state == Wolf.State.RECOVER && gap <= WOLF_GAP) pressed.add(Input.Keys.K);
        else if (state == Wolf.State.RECOVER) held.add(Input.Keys.D);
        return true;
    }

    private boolean gobAhead(Rectangle me) {
        if (snail == null || !snail.isBreakable()) return false;
        float gap = snail.breakableInto(scratch).x - (me.x + me.width);
        return gap >= 0 && gap <= GOB_JUMP_GAP;
    }

    private static boolean within(Rectangle me, Rectangle other, float gap) {
        return other.x >= me.x && other.x - (me.x + me.width) < gap;
    }
}
