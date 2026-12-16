package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.entity.Hitbox;

/**
 * A monster whose death clip ends in the body it leaves (D101, #478): the Bat, the RedMob and the YellowMob. Killed, it falls while the clip
 * plays and lies on the surface below; over a pit it is gone. The body keeps the live palette (D117), is harmless, counts as defeated and
 * lies still when an actor passes: all three are soft (D291), and hand {@link RemainsEnemy} no corners. The sword and a stomp (with the normal bounce) crumble
 * it, a fireball or a thrown torch burns it. What it shares with {@link BodyEnemy} is {@link RemainsEnemy}'s; what it does not (no poof, no
 * fade into a body sheet, no burn state of its own, a body box of its own) is here.
 */
public abstract class FallenEnemy<S extends Enum<S>> extends RemainsEnemy<S> {
    private enum Body { NONE, LYING, BURNING }

    private final S deathState;
    /** The lying body in the unflipped frame: what a weapon or a stomp reaches, its bottom edge the floor line. */
    private final Hitbox bodyBox;
    private Body body = Body.NONE;
    private float burnClock;

    /**
     * @param deathState the state whose one-shot clip plays at the kill and holds its last frame
     * @param bodyBox    the lying body's box in the unflipped frame
     * @param chips      the crumble chips, rgb triples of the monster's live palette
     */
    protected FallenEnemy(Assets assets, GameContext game, String spriteName, float x, float y, float w, float h,
                          float offNeg, float offPos, Class<S> stateType, S deathState, Hitbox bodyBox, float[][] chips) {
        super(assets, game, spriteName, x, y, w, h, offNeg, offPos, stateType, chips);
        this.deathState = deathState;
        this.bodyBox = bodyBox;
    }

    /** The frame the body rests on once the death clip is over and it lies; null keeps the clip's last frame. */
    protected TextureRegion restFrame() { return null; }

    /** The frame drawn now, once killed. */
    public TextureRegion bodyFrame() {
        TextureRegion rest = restFrame();
        return rest != null && isOnGround() && isCurrentAnimationFinished() ? rest : animations.get(current).getKeyFrame(stateTime);
    }

    @Override
    protected void setDefeated() {
        setState(deathState);
        body = Body.LYING;
        startRemains();
        velocity.setZero();
        setOnGround(false);
    }

    @Override
    public void update(float dt) {
        if (body == Body.NONE) { super.update(dt); return; }
        if (!game.isGameStarted() || isRemoved()) return;
        tickAnimation(dt);
        if (fall(dt)) return;
        if (body == Body.LYING) lie(dt);
        else { burnClock += dt; burn(dt, burnClock); }
    }

    @Override protected Hitbox bodyBox() { return bodyBox; }
    @Override protected void ignite() { body = Body.BURNING; burnClock = flameDue = 0; }
    @Override public boolean isRemains() { return body == Body.LYING && !isRemoved(); }

    /**
     * Alive, drawn as any actor. Killed, its death clip or resting frame, mirrored about the body, and darkening while it burns. Nothing allocates; the batch colour is put back.
     */
    @Override
    public void render(Batch batch) {
        if (body == Body.NONE) { super.render(batch); return; }
        float saved = batch.getPackedColor();
        if (body == Body.BURNING) {
            float tint = charAt(burnClock);
            batch.setColor(tint, tint, tint, 1);
        }
        drawSwung(batch, bodyFrame(), position.x, size.x, size.y, pivotX(), bodyBox.offsetY + bodyBox.height, 0);
        batch.setPackedColor(saved);
    }
}
