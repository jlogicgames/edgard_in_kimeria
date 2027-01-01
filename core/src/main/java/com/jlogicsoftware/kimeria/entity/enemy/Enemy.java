package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.Actor;
import com.jlogicsoftware.kimeria.entity.Hitbox;
import com.jlogicsoftware.kimeria.entity.LethalZones;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.physics.CollisionUtils;
import com.jlogicsoftware.kimeria.physics.GravityBody;
import com.jlogicsoftware.kimeria.world.RoomFx;
import com.jlogicsoftware.kimeria.world.RoomGround;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Port of Dart's {@code Enemy} base class. */
public abstract class Enemy<S extends Enum<S>> extends Actor<S> implements GravityBody, LethalZones {
    protected static final float TILE_SIZE = 16f;
    /** Upward speed the player gets from stomping an enemy: his own jump's, so it grew with him (D166). */
    protected static final float BOUNCE_HEIGHT = Player.JUMP_SPEED;
    /** How far (px) the player's feet may sit below the enemy's top on the previous frame and still count as above it. */
    private static final float STOMP_TOLERANCE = 2f;
    /** Height of the body, from the top, where a sword hit lands: the same fraction as the boss's. */
    private static final float BLOOD_IMPACT_Y_FRACTION = .45f;
    /** The load checks take a top this near a line for that line's floor, and blocks this near each other for one floor (px). */
    protected static final float FLOOR_SLACK = 1f;

    protected final Assets assets;
    protected final GameContext game;
    protected final String spriteName;
    protected final float offNeg, offPos;
    public final Vector2 velocity = new Vector2();
    private boolean onGround = false;
    protected float rangeNeg, rangePos;
    protected float moveDirection = 0;
    protected Player player;
    /** The room it is in and what it shows there; null in a test that gives it none. A monster knows no more of the level (#977). */
    protected RoomGround ground;
    protected RoomFx fx;
    /** Set true once a hit animation starts; removes the enemy once it finishes playing. */
    protected boolean pendingRemoval = false;

    protected Enemy(Assets assets, GameContext game, String spriteName, float x, float y, float w, float h,
                     float offNeg, float offPos, Class<S> stateType) {
        super(x, y, w, h, stateType);
        this.assets = assets;
        this.game = game;
        this.spriteName = spriteName;
        this.offNeg = offNeg;
        this.offPos = offPos;
    }

    public boolean isDefeated() { return pendingRemoval || isRemoved(); }

    /** A rebuilt traversal graph must never leave support references pointing at old platforms. */
    public void revisit(Player nextPlayer) {
        setPlayer(nextPlayer);
        setOnGround(false);
        if (this instanceof com.jlogicsoftware.kimeria.physics.CollideBody body) body.setCurrentEscalator(null);
    }

    public void setPlayer(Player player) {
        this.player = player;
    }

    public void setRoom(RoomGround ground, RoomFx fx) {
        this.ground = ground;
        this.fx = fx;
    }

    protected com.badlogic.gdx.graphics.g2d.Animation<com.badlogic.gdx.graphics.g2d.TextureRegion> spriteAnimation(
        int amount, float stepTime, float frameW, float frameH, float originX, float originY) {
        return assets.animation("images/enemy/" + spriteName + ".png", amount, stepTime, frameW, frameH, originX, originY);
    }

    @Override
    public Vector2 position() {
        return position;
    }

    @Override
    public Vector2 velocity() {
        return velocity;
    }

    @Override
    public boolean isOnGround() {
        return onGround;
    }

    @Override
    public void setOnGround(boolean value) {
        onGround = value;
    }

    /**
     * What touching this enemy costs the player, when different from the body {@link #hitbox}. The
     * body is the generous box: sword hits, stomps and terrain use it. The hurtbox is what actually
     * kills, and must not reach past the drawn art, or the enemy kills before it visibly touches.
     * Null means the body is also the hurtbox.
     */
    protected Hitbox hurtbox;

    /** The area that kills the player on touch, in world space. */
    public Rectangle hurtBounds() {
        return boundsOf(hurtbox != null ? hurtbox : hitbox);
    }

    private boolean hurtsPlayer() {
        Hitbox shape = hurtbox != null ? hurtbox : hitbox;
        return CollisionUtils.overlaps(shape, boundsInto(shape, bodyScratch), player.hitboxBoundsInto(otherScratch));
    }

    /**
     * Contact with the player (the caller has checked that the player overlaps the body). A sword
     * hit ({@code gotHit}) or a stomp from above defeats the enemy; any other contact kills the
     * player only if the hurtbox is touched, and leaves the enemy where it is.
     */
    @Override
    public void collidedWithActor(boolean gotHit) {
        if (pendingRemoval) return;
        boolean stomped = !gotHit && stompedByPlayer();
        if (gotHit || stomped) {
            if (game.playSounds()) game.playSound("bounce");
            if (stomped) player.velocity.y = -BOUNCE_HEIGHT;
            setDefeated();
            pendingRemoval = true;
        } else if (hurtsPlayer()) {
            player.collidedWithActor(false);
        }
    }

    /**
     * The player's sword reaches this enemy (#319). It defeats it like {@code collidedWithActor(true)} and, only when that
     * hit is the kill, sprays one light burst of blood away from the hero. Already defeated enemies spray nothing, and
     * fireballs, thrown stones and room resets keep calling {@code collidedWithActor} directly, so they never bleed.
     */
    public void hitBySword() {
        if (isDefeated()) return;
        collidedWithActor(true);
        if (!pendingRemoval) return;
        Rectangle body = hitboxBounds();
        float direction = player.hitboxBounds().x + player.hitbox.width / 2 < body.x + body.width / 2 ? 1 : -1;
        fx.blood.sprayLight(direction > 0 ? body.x : body.x + body.width, body.y + body.height * BLOOD_IMPACT_Y_FRACTION,
            direction, bloodFloorY(body));
    }

    /** A fireball or a thrown torch reaches this enemy. Like any ranged hit, unless it burns differently (the mosquito swarm). */
    public void hitByFire() { collidedWithActor(true); }

    /**
     * True when this enemy's striking part (a wolf's jaws arriving in a bite) lies in {@code area}. A fireball on the frame it is
     * cast also hits there (#503, D166): the bite that would land next frame meets the ball at point blank, so the ball wins the
     * tie at every distance the jaws arrive from. Most enemies strike with their body and return false.
     */
    public boolean strikeOverlaps(com.badlogic.gdx.math.Rectangle area) { return false; }

    /** False for an enemy the blade passes through (the mosquito swarm): it reacts apart from the others and never takes the swing. */
    public boolean stopsSword() { return true; }

    /** True for an enemy whose contact counts while the hero swings (the boss, the mosquito swarm); others are held off by the swing. */
    public boolean touchesDuringSwing() { return false; }

    /** Where this enemy's drops land: the bottom of its body, the floor line of something standing on the ground. */
    protected float bloodFloorY(Rectangle body) { return body.y + body.height; }

    /** True when the player is moving down and was entirely above this enemy's hitbox on the previous frame. */
    protected boolean stompedByPlayer() {
        return isStomp(player.velocity.y, player.previousFeetY(), hitboxBoundsInto(bodyScratch).y);
    }

    /** Y grows downwards: a stomp needs the player to be falling and to have started the frame above the enemy's top edge. */
    static boolean isStomp(float playerVelocityY, float playerPreviousFeetY, float enemyTop) {
        return playerVelocityY > 0 && playerPreviousFeetY <= enemyTop + STOMP_TOLERANCE;
    }

    /**
     * -1 or 1 towards the player, judged by hitbox centres. Within a small dead zone it returns
     * {@code current}, so an enemy standing right on the player doesn't flip every frame.
     */
    protected float directionToPlayer(float current) {
        Rectangle me = hitboxBoundsInto(bodyScratch);
        Rectangle target = player.hitboxBoundsInto(otherScratch);
        float dx = (target.x + target.width / 2f) - (me.x + me.width / 2f);
        return Math.abs(dx) < 2f ? current : Math.signum(dx);
    }

    /** True when the player's body is inside this enemy's patrol range and on its level, judged by hitboxes. */
    protected boolean playerInRange() {
        Rectangle me = hitboxBoundsInto(bodyScratch);
        Rectangle target = player.hitboxBoundsInto(otherScratch);
        float centre = target.x + target.width / 2f;
        return centre >= rangeNeg && centre <= rangePos
            && target.y + target.height > me.y && target.y < me.y + me.height;
    }

    /** What its touch costs, always live, and its blow. {@link BodyEnemy}, whose touch is harmless, leaves it to each monster. */
    @Override public void lethalZones(Zones out) {
        if (isDefeated()) return;
        out.box(true, boundsInto(hurtbox != null ? hurtbox : hitbox, bodyScratch));
        showAttack(out);
    }

    protected final void showAttack(Zones out) {
        Rectangle attack = attackBoundsInto(attackScratch);
        if (attack != null) out.box(isAttackActive(), attack);
    }

    /** The area that currently hurts the player on top of the body hitbox, or null if this enemy has no melee attack. */
    public Rectangle attackBounds() {
        return null;
    }

    /** True when the attack area overlaps the player's body; per-frame code, so it builds no rectangle. */
    protected boolean attackTouchesPlayer() {
        Rectangle attack = attackBoundsInto(attackScratch);
        return attack != null && attack.overlaps(player.hitboxBoundsInto(otherScratch));
    }

    /** {@link #attackBounds()} written into {@code out} (returned), or null without a melee attack. */
    protected Rectangle attackBoundsInto(Rectangle out) {
        return null;
    }

    /** True while {@link #attackBounds()} is actually dangerous (the strike frame, not the wind-up). */
    public boolean isAttackActive() {
        return false;
    }

    /** Switches to the enemy's defeat animation; the enemy is removed once it finishes. */
    protected abstract void setDefeated();

    /** The length of a warning of {@code base} seconds as the longer-warnings assist has it: the sample the monsters' wind-ups share (the red mob's whip and the boss's sweep take {@code unhalvedDuration} instead). */
    protected float warningSeconds(float base) {
        TrapWarnings warnings = game.trapWarnings();
        return warnings != null ? warnings.duration(base) : base;
    }

    /** What is wrong with the object's size or with its range, in tiles either way of it; null when fine (the load-time checks). */
    protected static String rangeProblem(float w, float h, float offNeg, float offPos) {
        if (!(w > 0) || !(h > 0)) return "needs positive bounds";
        return Float.isFinite(offNeg) && Float.isFinite(offPos) && offNeg >= 0 && offPos >= 0 ? null : "needs finite, non-negative offNeg and offPos";
    }

    /** The name of the first standing place (the entrance, a checkpoint, a portal, the exit) that {@code area} overlaps, or null: for the load-time checks. */
    protected static String crosses(Rectangle path, Map<String, Rectangle> standing) {
        for (Map.Entry<String, Rectangle> place : standing.entrySet()) if (path.overlaps(place.getValue())) return place.getKey();
        return null;
    }

    /** True when floor tops on the line {@code floor} cover {@code left} to {@code right}; blocks that meet within {@value #FLOOR_SLACK} px are one floor. */
    protected static boolean gapless(List<Rectangle> floors, float left, float right, float floor) {
        float covered = left;
        List<Rectangle> spans = new ArrayList<>();
        for (Rectangle f : floors) if (Math.abs(f.y - floor) < FLOOR_SLACK) spans.add(f);
        spans.sort((a, b) -> Float.compare(a.x, b.x));
        for (Rectangle f : spans) if (f.x <= covered + FLOOR_SLACK) covered = Math.max(covered, f.x + f.width);
        return covered >= right;
    }

    /** True when {@code box} overlaps any of {@code rects} (the load-time checks). */
    protected static boolean hits(Rectangle box, List<Rectangle> rects) {
        for (Rectangle r : rects) if (r.overlaps(box)) return true;
        return false;
    }

    /** It stays in its range, but one a leap or a lunge left past an end ({@code was} the x before the move) may come back in, and is never snapped back. */
    protected void clampToRange(float was) {
        float low = Math.min(rangeNeg, was), high = Math.max(rangePos, was);
        if (position.x < low) position.x = low;
        else if (position.x > high) position.x = high;
    }

    /** The sum of a timed sequence's step lengths. */
    protected static float totalOf(float[] seconds) {
        float total = 0;
        for (float s : seconds) total += s;
        return total;
    }

    /** The step of the timed sequence {@code seconds} that {@code clock} is in; the last once it is past the end (the notice's body language). */
    protected static int stepAt(float clock, float[] seconds) {
        float elapsed = 0;
        for (int i = 0; i < seconds.length; i++) {
            elapsed += seconds[i];
            if (clock < elapsed) return i;
        }
        return seconds.length - 1;
    }

    /** Subclasses implement their own AI/physics tick here. */
    public abstract void updateEnemy(float dt);

    @Override
    public void update(float dt) {
        if (!game.isGameStarted()) return;

        if (pendingRemoval) {
            tickAnimation(dt);
            if (isCurrentAnimationFinished()) {
                removeFromParent();
            }
            return;
        }
        updateEnemy(dt);
        tickAnimation(dt);
    }
}
