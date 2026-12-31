package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.entity.Hitbox;
import com.jlogicsoftware.kimeria.entity.player.Player;

import java.util.List;

/**
 * A Forest mob's life on its ground (D173), shared by the {@link RedMob} and the {@link YellowMob}. Calm, it walks, stands
 * and sometimes looks back, inside its authored range, in a rhythm of {@value #BEATS} beats that looks random and is worked
 * out from a seed, so it repeats exactly after every death and revisit (D7). Seeing the hero it notices him in its own body
 * language and voice (D100), then runs at him; losing him it stays alert for {@value #ALERT_SECONDS} s before it is calm
 * again. Nothing allocates per frame.
 */
public abstract class WalkingMob<S extends Enum<S>> extends FallenEnemy<S> {
    public enum Mood {CALM, NOTICING, CHASING, ALERT}

    public static final int BEATS = 8;
    public static final float WALK_SPEED = 30f, RUN_SPEED = 80f;
    public static final float WALK_MIN_SECONDS = .6f, WALK_MAX_SECONDS = 2.2f, STAND_MIN_SECONDS = .5f, STAND_MAX_SECONDS = 1.8f;
    public static final float NOTICE_SECONDS = .5f, ALERT_SECONDS = 1f;
    /** A walking mob also notices a hero this close to its body, so a calm walk never runs into him unnoticed. */
    public static final float BUMP_REACH = 16f;
    /** A solid this high over its feet is no cover from a chase: it hops on to it (D336, one tile). */
    public static final float STEP_HEIGHT = 16f;
    /** The hop: its launch, about 20 px up under the common gravity, and how far ahead of a running body the solid is when it leaves the ground. */
    private static final float HOP_SPEED = 153f, HOP_REACH = 12f;
    /** Where the two notice frames change: the first pose, the second, the first, the second. */
    private static final float POSE_2 = .15f, POSE_3 = .25f, POSE_4 = .4f;
    /** The body of both mobs in their 48x32 frame, its bottom on the feet: a pixel or more round the art, easy to hit and to stomp (D10). */
    private static final float BODY_X = 6, BODY_Y = 4, BODY_WIDTH = 20, BODY_HEIGHT = 28;
    /**
     * What kills on touch stays inside the art: x 5..25, y 3..32 of the red mob (red-mob.grid; its run's back foot reaches x 2) and
     * x 7..25, y 5..32 of the yellow one (yellow-mob.grid).
     */
    private static final float HURT_X = 10, HURT_Y = 6, HURT_WIDTH = 14, HURT_HEIGHT = 26;
    private static final float LOOK_BACK_SHARE = .4f, TIME_SLACK = 1e-4f, HALF = .5f;
    private static final int WALK_SALT = 1, STAND_SALT = 2, HEADING_SALT = 3, LOOK_SALT = 4, SIDES = 2;
    private static final int FRAME = 48, FRAME_HEIGHT = 32, NOTICE_ROW = 3 * FRAME_HEIGHT, RUN_ROW = FRAME_HEIGHT, HIT_ROW = 4 * FRAME_HEIGHT, IDLE_ROW = 5 * FRAME_HEIGHT;
    private static final int RUN_FRAMES = 4, WALK_FRAMES = 4, NOTICE_FRAMES = 2;
    /** The notice's frames are picked by index ({@link #tickAnimation}), so each lasts one whole unit of animation time. */
    private static final float NOTICE_FRAME_UNIT = 1f;
    /** How fast the drawing's facing follows a change of mind, per frame, as the mobs always have. */
    private static final float TURN_BLEND = .1f;
    /** The integer hash behind the rhythm: its multipliers, shifts and the span of the 16 bits it keeps. */
    private static final int SEED_MIX = 0x9E3779B9, BEAT_MIX = 0x85EBCA6B, SALT_MIX = 0xC2B2AE35;
    private static final int FIRST_ROUND = 0x7FEB352D, SECOND_ROUND = 0x846CA68B, HALF_SHIFT = 16, ODD_SHIFT = 15;
    private static final float HASH_SPAN = 65535f;

    private final S idleState, runState, walkState, noticeState;
    private final String noticeSound;
    private final float spawnX, spawnY;
    private final float[] walkSeconds = new float[BEATS], standSeconds = new float[BEATS], headings = new float[BEATS];
    private final boolean[] looksBack = new boolean[BEATS];
    private final Rectangle probe = new Rectangle(), reach = new Rectangle();
    private Mood mood = Mood.CALM;
    private boolean standing, looked, hopping;
    private int beat;
    private float clock, heading;
    /** The way it runs or means to; {@link #moveDirection} follows it and turns the drawing. */
    protected float targetDirection;

    protected WalkingMob(Assets assets, GameContext game, String spriteName, float x, float y, float w, float h,
                         float offNeg, float offPos, Class<S> stateType, S deathState, Hitbox bodyBox, float[][] chips,
                         S idleState, S runState, S walkState, S noticeState, float runStep, String noticeSound) {
        super(assets, game, spriteName, x, y, w, h, offNeg, offPos, stateType, deathState, bodyBox, chips);
        this.idleState = idleState;
        this.runState = runState;
        this.walkState = walkState;
        this.noticeState = noticeState;
        this.noticeSound = noticeSound;
        hitbox = Hitbox.rect(BODY_X, BODY_Y, BODY_WIDTH, BODY_HEIGHT);
        hurtbox = Hitbox.rect(HURT_X, HURT_Y, HURT_WIDTH, HURT_HEIGHT);
        spawnX = x;
        spawnY = y;
        rangeNeg = x - offNeg * TILE_SIZE;
        rangePos = x + offPos * TILE_SIZE;
        putAnimation(idleState, spriteAnimation(RUN_FRAMES, runStep, FRAME, FRAME_HEIGHT, 0, IDLE_ROW), true);
        putAnimation(runState, spriteAnimation(RUN_FRAMES, runStep, FRAME, FRAME_HEIGHT, 0, RUN_ROW), true);
        putAnimation(deathState, spriteAnimation(RUN_FRAMES, runStep, FRAME, FRAME_HEIGHT, 0, HIT_ROW), false);
        setState(idleState);
        // The walk is the run slowed in the ratio of the speeds, so the feet keep pace with the ground.
        putAnimation(walkState, spriteAnimation(WALK_FRAMES, runStep * RUN_SPEED / WALK_SPEED, FRAME, FRAME_HEIGHT, 0, RUN_ROW), true);
        putAnimation(noticeState, spriteAnimation(NOTICE_FRAMES, NOTICE_FRAME_UNIT, FRAME, FRAME_HEIGHT, 0, NOTICE_ROW), false);
        setRhythmSeed(0);
    }

    /**
     * Works out the rhythm of this mob and starts it afresh. The level passes the Tiled object id, or the object's {@code rhythm}
     * property where a room needs another one.
     */
    public void setRhythmSeed(int seed) {
        for (int i = 0; i < BEATS; i++) {
            walkSeconds[i] = MathUtils.lerp(WALK_MIN_SECONDS, WALK_MAX_SECONDS, unit(seed, i, WALK_SALT));
            standSeconds[i] = MathUtils.lerp(STAND_MIN_SECONDS, STAND_MAX_SECONDS, unit(seed, i, STAND_SALT));
            headings[i] = unit(seed, i, HEADING_SALT) < HALF ? -1 : 1;
            looksBack[i] = unit(seed, i, LOOK_SALT) < LOOK_BACK_SHARE;
        }
        calmAtSpawn();
    }

    /** A fraction in 0..1 fixed by its three numbers: an integer hash, the same on every platform. */
    private static float unit(int seed, int beat, int salt) {
        int x = seed * SEED_MIX + beat * BEAT_MIX + salt * SALT_MIX;
        x ^= x >>> HALF_SHIFT;
        x *= FIRST_ROUND;
        x ^= x >>> ODD_SHIFT;
        x *= SECOND_ROUND;
        x ^= x >>> HALF_SHIFT;
        return (x >>> HALF_SHIFT) / HASH_SPAN;
    }

    private void calmAtSpawn() {
        mood = Mood.CALM;
        standing = looked = hopping = false;
        beat = 0;
        clock = 0;
        heading = walks() ? headings[0] : -1;
        targetDirection = moveDirection = -1;
        facingRight = false;
        velocity.setZero();
    }

    /**
     * The load check (#977): some floor under its feet where it starts, or it falls out of its room before the hero comes. Half over
     * an edge it stands, and its walk never steps off. And no solid it cannot hop on to in its range (D336), or a hero behind it is
     * noticed and never reached. {@code floors}: every collision box it can stand on; {@code solids}: those that stop a body.
     * Null when fine, else what is wrong.
     */
    public static String problem(float x, float y, float offNeg, float offPos, List<Rectangle> floors, List<Rectangle> solids) {
        float left = x + BODY_X, feet = y + BODY_Y + BODY_HEIGHT;
        boolean stands = false;
        for (Rectangle f : floors) stands |= Math.abs(f.y - feet) < FLOOR_SLACK && f.x < left + BODY_WIDTH && f.x + f.width > left;
        if (!stands) return "has no floor under its feet where it starts";
        float from = x - offNeg * TILE_SIZE, to = x + offPos * TILE_SIZE; // where the hero's centre is noticed: a wall past it cuts nothing
        for (Rectangle s : solids)
            if (s.x < to && s.x + s.width > from && s.y < feet - STEP_HEIGHT - FLOOR_SLACK && s.y + s.height > feet - BODY_HEIGHT)
                return "has a solid in its range that is higher than the " + (int) STEP_HEIGHT + " px it can hop";
        return null;
    }

    public Mood mood() { return mood; }
    /** Where the level placed it: what names a mob once it has walked. */
    public float spawnX() { return spawnX; }
    /** The ends of its range, for the hero's centre and its own place. */
    public float rangeLeft() { return rangeNeg; }
    public float rangeRight() { return rangePos; }
    public int beat() { return beat; }
    public float beatWalkSeconds(int i) { return walkSeconds[i]; }
    public float beatStandSeconds(int i) { return standSeconds[i]; }
    /** False for a mob with an empty range (the forest-1 tunnel guard): it never walks. */
    public boolean walks() { return rangePos > rangeNeg; }

    /** A living mob comes back to a revisited room calm at its spawn, at the first beat, so the rhythm is the same (D173). */
    @Override
    public void revisit(Player nextPlayer) {
        super.revisit(nextPlayer);
        if (isDefeated()) return;
        position.set(spawnX, spawnY);
        calmAtSpawn();
        setState(idleState);
    }

    /** Turns the drawing towards the way it moves, as the mobs always have: a few frames after a change of mind. */
    protected void turnToHeading() {
        if ((moveDirection < 0 && facingRight) || (moveDirection > 0 && !facingRight)) facingRight = !facingRight;
    }

    /** One frame of behaviour while no attack is under way: sets {@code velocity.x}, moves, and picks the state. */
    protected void live(float dt) {
        velocity.x = 0;
        if (grounded()) hopping = false;
        if (mood == Mood.CALM) {
            if (noticesHero()) startNotice();
            else calm(dt);
        } else if (mood == Mood.NOTICING) {
            clock += dt;
            if (clock >= NOTICE_SECONDS - TIME_SLACK) enter(playerInRange() ? Mood.CHASING : Mood.ALERT);
        } else if (mood == Mood.ALERT) {
            if (playerInRange()) enter(Mood.CHASING);
            else if (hopping || offEdge(dt)) runOn(dt); // the hero is gone in mid-hop or half off a block: it does not stop in the air
            else wait(dt);
        } else if (!playerInRange()) {
            enter(Mood.ALERT);
        }
        if (mood == Mood.CHASING) chase(dt);
        moveDirection = MathUtils.lerp(moveDirection, targetDirection, TURN_BLEND);
        setState(mood == Mood.NOTICING ? noticeState : velocity.x == 0 ? idleState
            : mood == Mood.CALM ? walkState : runState);
    }

    /** Called when an attack ends: it runs on at once if the hero is still in range, else it stays alert (D173). */
    protected void afterAttack() { enter(playerInRange() ? Mood.CHASING : Mood.ALERT); }

    private void enter(Mood next) {
        mood = next;
        clock = 0;
    }

    /** The hero seen: inside the range at the mob's height, or, while it walks, within {@value #BUMP_REACH} px of its body. */
    private boolean noticesHero() {
        if (player == null || player.isGotHit()) return false;
        if (playerInRange()) return true;
        if (!walks() || standing) return false;
        Rectangle me = hitboxBoundsInto(bodyScratch);
        reach.set(me.x - BUMP_REACH, me.y, me.width + SIDES * BUMP_REACH, me.height);
        return reach.overlaps(player.hitboxBoundsInto(otherScratch));
    }

    private void startNotice() {
        enter(Mood.NOTICING);
        faceHero();
        if (game.playSounds()) game.playSound(noticeSound);
    }

    private void faceHero() {
        targetDirection = directionToPlayer(facingRight ? 1 : -1);
        moveDirection = targetDirection;
        facingRight = targetDirection > 0;
    }

    private void chase(float dt) {
        targetDirection = directionToPlayer(targetDirection);
        if (stepAhead(targetDirection, HOP_REACH)) hop();
        runOn(dt);
    }

    private void runOn(float dt) {
        velocity.x = targetDirection * RUN_SPEED;
        position.x += velocity.x * dt;
    }

    /** Standing, not merely last seen on a floor: {@code isOnGround} stays true for a mob that ran off an edge. */
    private boolean grounded() { return isOnGround() && velocity.y == 0; }

    /** True when a solid stops the body within {@code far} px that way and the body fits over it, {@value #STEP_HEIGHT} px higher. */
    private boolean stepAhead(float way, float far) {
        if (ground == null || !grounded()) return false;
        Rectangle body = hitboxBoundsInto(bodyScratch);
        probe.set(way > 0 ? body.x + body.width : body.x - far, body.y, far, body.height - 1);
        if (!ground.blocksObject(probe, false)) return false;
        probe.y -= STEP_HEIGHT;
        return !ground.blocksObject(probe, false);
    }

    private boolean away() { return position.x < rangeNeg || position.x > rangePos || Math.abs(position.y - spawnY) > FLOOR_SLACK; }

    /** True when the floor that way lies one step lower and nothing stands before the body: it may walk down on its way home. */
    private boolean stepBelow(float way, float dt) {
        if (ground == null || !grounded()) return false;
        Rectangle body = hitboxBoundsInto(bodyScratch);
        float edge = way > 0 ? body.x + body.width + way * WALK_SPEED * dt : body.x + way * WALK_SPEED * dt - 1;
        return !ground.blocksObject(probe.set(edge, body.y, 1, body.height + STEP_HEIGHT - 1), false)
            && ground.spiderFloorAt(probe.set(edge, body.y + body.height + STEP_HEIGHT + 1, 1, 1));
    }

    /** More than half off a block it is leaving, with the floor one step lower. */
    private boolean offEdge(float dt) {
        if (!stepBelow(targetDirection, dt)) return false;
        Rectangle body = hitboxBoundsInto(bodyScratch);
        return !ground.spiderFloorAt(probe.set(body.x + body.width * HALF, body.y + body.height + 1, 1, 1));
    }

    private void hop() {
        hopping = true;
        velocity.y = -HOP_SPEED;
        setOnGround(false);
    }

    /** Alert and standing, facing where the hero went; after {@value #ALERT_SECONDS} s, calm again with the next pause, or on its way home. */
    private void wait(float dt) {
        if (walks() && player != null) faceHero();
        clock += dt;
        if (clock < ALERT_SECONDS - TIME_SLACK) return;
        enter(Mood.CALM);
        beat = (beat + 1) % BEATS;
        standing = !away(); // on a block it does not linger: it goes home
        looked = true; // it has just looked
        heading = facingRight ? 1 : -1;
    }

    private void calm(float dt) {
        if (!walks()) return;
        clock += dt;
        if (standing) {
            if (looksBack[beat] && !looked && clock >= standSeconds[beat] * HALF) {
                looked = true;
                heading = -heading;
            }
            if (clock >= standSeconds[beat]) {
                standing = false;
                clock = 0;
                beat = (beat + 1) % BEATS;
                heading = headings[beat];
            }
        } else {
            if (hopping) walkOn(dt);
            else if (grounded()) step(dt); // falling off a block it neither walks nor turns
            if (!hopping && !away() && clock >= walkSeconds[beat]) { // no pause on the way home: half off a block it would stand in the air
                standing = true;
                looked = false;
                clock = 0;
            }
        }
        targetDirection = moveDirection = heading;
        facingRight = heading > 0;
    }

    /** One step of the walk; at the end of its ground it turns, and with no way either side it stays. */
    private void step(float dt) {
        // A chase may have left it outside its range or on a block: walk home first, over the block and down off it (D336).
        boolean away = away();
        if (away) heading = position.x < spawnX ? 1 : -1;
        if (away && stepAhead(heading, HOP_REACH * WALK_SPEED / RUN_SPEED)) hop(); // slower, so from nearer, or it falls short
        else if (!canStep(heading, dt) && !(away && stepBelow(heading, dt))) {
            if (!canStep(-heading, dt)) return;
            heading = -heading;
        }
        walkOn(dt);
    }

    private void walkOn(float dt) {
        velocity.x = heading * WALK_SPEED;
        position.x += velocity.x * dt;
    }

    /** True when a step that way stays in the range (or leads back to it), on floor and clear of solids. */
    private boolean canStep(float way, float dt) {
        float dx = way * WALK_SPEED * dt, next = position.x + dx;
        if (way > 0 ? next > rangePos : next < rangeNeg) return false;
        if (ground == null) return true;
        Rectangle body = hitboxBoundsInto(bodyScratch);
        float edge = way > 0 ? body.x + body.width + dx : body.x + dx - 1;
        float floor = body.y + body.height;
        return ground.spiderFloorAt(probe.set(edge, floor + 1, 1, 1))
            && !ground.blocksObject(probe.set(edge, body.y, 1, body.height - 1), false);
    }

    /** The notice plays its two frames by its own clock; every other state animates as any actor. */
    @Override
    protected void tickAnimation(float dt) {
        if (current != noticeState) {
            super.tickAnimation(dt);
            return;
        }
        stateTime = clock < POSE_2 || (clock >= POSE_3 && clock < POSE_4) ? 0 : 1;
    }
}
