package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.entity.Hitbox;

/**
 * A monster whose death clip ends in the body it leaves (D101, #478): the Bat, the RedMob and the YellowMob. Killed, it falls while the clip
 * plays and lies on the surface below; over a pit it is gone. The body keeps the live palette (D117), is harmless, counts as defeated and
 * reacts to any actor passing (D119): a small one rocks, a big one twitches, silently. The sword and a stomp (with the normal bounce) crumble
 * it, a fireball or a thrown torch burns it. What it shares with {@link BodyEnemy} is {@link RemainsEnemy}'s; what it does not (no poof, no
 * fade into a body sheet, no burn state of its own, a body box of its own) is here.
 */
public abstract class FallenEnemy<S extends Enum<S>> extends RemainsEnemy<S> {
    /** A big body's twitch: a 1 px shudder of the same frame for this long, as the wolf's. */
    public static final float TWITCH_SECONDS = Wolf.TWITCH_SECONDS;
    private static final float TWITCH_STEP = .05f, TWITCH_PIXELS = 1;

    private enum Body { NONE, LYING, BURNING }

    private final S deathState;
    /** The lying body in the unflipped frame: what a weapon or a stomp reaches, its bottom edge the floor line. */
    private final Hitbox bodyBox;
    private final boolean twitches;
    private Body body = Body.NONE;
    private float burnClock, twitchClock;

    /**
     * @param deathState the state whose one-shot clip plays at the kill and holds its last frame
     * @param bodyBox    the lying body's box in the unflipped frame
     * @param chips      the crumble chips, rgb triples of the monster's live palette
     * @param twitches   true for a big body, which twitches; a small one rocks
     */
    protected FallenEnemy(Assets assets, GameContext game, String spriteName, float x, float y, float w, float h,
                          float offNeg, float offPos, Class<S> stateType, S deathState, Hitbox bodyBox, float[][] chips,
                          boolean twitches) {
        super(assets, game, spriteName, x, y, w, h, offNeg, offPos, stateType, chips);
        this.deathState = deathState;
        this.bodyBox = bodyBox;
        this.twitches = twitches;
    }

    /** The frame the body rests on once the death clip is over and it lies; null keeps the clip's last frame. */
    protected TextureRegion restFrame() { return null; }

    /** A big body's twitch now, in px: 0 at rest, and always for a small body. */
    public float twitch() {
        if (!twitches || body != Body.LYING || twitchClock >= TWITCH_SECONDS) return 0;
        return (((int) (twitchClock / TWITCH_STEP)) & 1) == 0 ? TWITCH_PIXELS : -TWITCH_PIXELS;
    }

    /** The frame drawn now, once killed. */
    public TextureRegion bodyFrame() {
        TextureRegion rest = restFrame();
        return rest != null && isOnGround() && isCurrentAnimationFinished() ? rest : animations.get(current).getKeyFrame(stateTime);
    }

    @Override
    protected void setDefeated() {
        setState(deathState);
        body = Body.LYING;
        heroNear = moverNear = false;
        swing.reset();
        twitchClock = TWITCH_SECONDS;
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
    /** Nothing but a stomp reaches the body in the air, nor while the death clip still shows it falling over: it answers once it lies. */
    @Override protected boolean rocks() { return isOnGround() && isCurrentAnimationFinished(); }
    @Override protected void react(float direction) { if (twitches) twitchClock = 0; else swing.push(direction); }
    @Override protected void rest(float dt) {
        if (!twitches) swing.update(dt);
        else if (twitchClock < TWITCH_SECONDS) twitchClock += dt;
    }
    @Override protected void ignite() { body = Body.BURNING; burnClock = flameDue = 0; }
    @Override public boolean isRemains() { return body == Body.LYING && !isRemoved(); }

    /**
     * Alive, drawn as any actor. Killed, its death clip or resting frame, swung about the bottom of the body or shifted by the
     * twitch, and darkening while it burns. Nothing allocates; the batch colour is put back.
     */
    @Override
    public void render(Batch batch) {
        if (body == Body.NONE) { super.render(batch); return; }
        float saved = batch.getPackedColor();
        if (body == Body.BURNING) {
            float tint = charAt(burnClock);
            batch.setColor(tint, tint, tint, 1);
        }
        // Mirrored by a negative scale about the pivot, which is where Actor mirrors a live frame.
        batch.draw(bodyFrame(), position.x + twitch(), position.y, pivotX(), bodyBox.offsetY + bodyBox.height, size.x, size.y,
            facingRight ? 1 : -1, 1, swing.angle());
        batch.setPackedColor(saved);
    }
}
