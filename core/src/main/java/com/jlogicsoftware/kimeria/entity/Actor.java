package com.jlogicsoftware.kimeria.entity;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.physics.CollisionUtils;

import java.util.EnumMap;
import java.util.Map;

/**
 * Port of Dart's {@code Actor}: a {@code SpriteAnimationGroupComponent} with
 * a hitbox that may differ from the drawn sprite bounds.
 *
 * <p>Flame's {@code animationTicker.completed} future (awaited all over the
 * original code to sequence things after a one-shot animation finishes) has
 * no synchronous equivalent, so subclasses instead poll
 * {@link #isCurrentAnimationFinished()} once per frame from their own
 * update() to drive their phase state machines -- see {@code Player} for
 * the respawn/checkpoint sequences.
 *
 * @param <S> the actor's state enum (idle/running/... etc.)
 */
public abstract class Actor<S extends Enum<S>> extends Entity {
    public Hitbox hitbox = Hitbox.rect(0, 0, 0, 0);
    protected final Map<S, Animation<TextureRegion>> animations;
    protected S current;
    protected float stateTime = 0f;

    protected Actor(float x, float y, float w, float h, Class<S> stateType) {
        super(x, y, w, h);
        animations = new EnumMap<>(stateType);
    }

    protected void putAnimation(S state, Animation<TextureRegion> animation, boolean loop) {
        animation.setPlayMode(loop ? Animation.PlayMode.LOOP : Animation.PlayMode.NORMAL);
        animations.put(state, animation);
    }

    public void setState(S state) {
        if (state != current) {
            current = state;
            stateTime = 0f;
        }
    }

    public S getState() {
        return current;
    }

    public float animationTime() { return stateTime; }

    public void restoreAnimationTime(float time) { stateTime = Math.max(0f, time); }

    protected void tickAnimation(float dt) {
        stateTime += dt;
    }

    public boolean isCurrentAnimationFinished() {
        Animation<TextureRegion> anim = animations.get(current);
        return anim == null || anim.isAnimationFinished(stateTime);
    }

    /**
     * Sprite-space X of the line this actor turns around: the centre of its body hitbox (or of
     * the sprite box if it has none). Turning mirrors everything about this line, so the body
     * stays exactly where it is and only the art and any attached boxes swap sides. Mirroring
     * about the sprite centre instead shifted an off-centre hitbox sideways on every turn.
     */
    protected float pivotX() {
        float w = hitbox.radius > 0 ? hitbox.radius * 2 : hitbox.width;
        return w > 0 ? hitbox.offsetX + w / 2f : size.x / 2f;
    }

    /** Horizontal hitbox offset for collision code. The body hitbox never moves when turning. */
    public float facingAwareOffsetX() {
        return hitbox.offsetX;
    }

    private final Rectangle overlapScratch = new Rectangle();
    /** Per-frame scratch for subclasses: this actor's body and another actor's body (see {@link #hitboxBoundsInto}). Valid only inside one method. */
    protected final Rectangle bodyScratch = new Rectangle(), otherScratch = new Rectangle(), attackScratch = new Rectangle();

    /** The hitbox in world space as a new rectangle (circles become their bounding square). */
    public Rectangle hitboxBounds() {
        return boundsOf(hitbox);
    }

    /** True when this actor's body hitbox (round if it is a circle) overlaps {@code rect}. */
    public boolean hitboxOverlaps(Rectangle rect) {
        return CollisionUtils.overlaps(hitbox, hitboxBoundsInto(overlapScratch), rect);
    }

    /** Any box authored for the unflipped sprite, placed in world space and mirrored about {@link #pivotX()} when facing left. Allocates: per-frame code uses {@link #boundsInto}. */
    public Rectangle boundsOf(Hitbox box) {
        return boundsInto(box, new Rectangle());
    }

    /** {@link #boundsOf} written into {@code out} (returned), for per-frame callers that must not allocate. */
    public Rectangle boundsInto(Hitbox box, Rectangle out) {
        float w = box.radius > 0 ? box.radius * 2 : box.width;
        float h = box.radius > 0 ? box.radius * 2 : box.height;
        float offsetX = facingRight ? box.offsetX : 2 * pivotX() - box.offsetX - w;
        return out.set(position.x + offsetX, position.y + box.offsetY, w, h);
    }

    /** The body hitbox in world space written into {@code out} (returned), without allocating. */
    public Rectangle hitboxBoundsInto(Rectangle out) {
        return boundsInto(hitbox, out);
    }

    public void collidedWithActor(boolean gotHit) {
    }

    @Override
    public void render(Batch batch) {
        Animation<TextureRegion> anim = animations.get(current);
        if (anim == null) return;
        drawFacing(batch, anim.getKeyFrame(stateTime), position.x, position.y, size.x, size.y);
    }

    /** A frame drawn as this actor faces: facing left it is mirrored about {@link #pivotX()}, so the body stays where it is. */
    protected final void drawFacing(Batch batch, TextureRegion frame, float x, float y, float w, float h) {
        drawTurned(batch, frame, x, y, w, h, !facingRight, 2 * pivotX());
    }
}
