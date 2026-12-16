package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.SpriteSheets;

/**
 * The body machine of a monster that leaves a body (D101, #977): Beetle, Hedgehog, Snail, Spider, Wolf, Owl, Magpie and
 * FlyingBeetle. Killed, it falls and lies as a harmless body; a hard one sways when an actor comes near, a stomp or the sword
 * crumbles it, a fireball or a torch burns it. What is the same in all eight lives here; what differs stays in the monster as a small
 * hook: where its puff is drawn ({@link #drawPoof}), how it falls
 * ({@link #settle}), when it is gone ({@link #finish}). Whether a passer sways it is its {@code corners} ({@link RemainsEnemy}).
 * The fall, the lying, the stomp, the passers, the burn and the crumble are {@link RemainsEnemy}'s, which the bat, the red mob and the yellow
 * mob share through {@link FallenEnemy}. {@link #update} runs the living monster's {@code updateEnemy} or the dead one's body; a
 * monster with a thing of its own still flying (Snail, Magpie) moves that first and calls {@link #updateBodyOrEnemy}.
 */
public abstract class BodyEnemy<S extends Enum<S>> extends RemainsEnemy<S> {
    /** The death's poof starts this long after the hit, once the fireball's own flash is spent; a crumble or a burn before it plays it at once. */
    public static final float POOF_DELAY = .08f;
    /** The active {@code dead} frame holds this long, then cross-fades into the body sheet over the second (D101; the same live palette since D117). */
    public static final float BODY_FADE_DELAY = .3f, BODY_FADE_SECONDS = .6f;
    private static final int SIDES = 2;

    /** The monster's strip, and the body sheet's cell, which the active {@code dead} frame fades into. */
    protected final TextureRegion[] frames;
    private final TextureRegion bodyFrame;
    private final S deadState, burnState;
    /** Seconds in the state; the burn runs on it. */
    protected float stateClock;
    /** Seconds since the kill: the poof and the fades run on it, through a burn too. */
    protected float deadClock;
    protected boolean poofDone;
    /** The step of its notice's body language it is in (0 outside it; the Owl has none). */
    protected int noticeStep;

    /**
     * @param deadState the state of a body lying or falling, {@code burnState} that of a burning one
     * @param chips     the crumble chips, rgb triples of the monster's live palette
     * @param sheet     the live strip, of which the first {@code frameCount} frames are the monster's; {@code bodySheet} its body
     * @param corners   the underside a hard body rolls on; none for a soft one ({@link RemainsEnemy})
     */
    protected BodyEnemy(Assets assets, GameContext game, String spriteName, float x, float y, float w, float h,
                        float offNeg, float offPos, Class<S> stateType, S deadState, S burnState, float[][] chips,
                        SpriteSheets.Sheet sheet, int frameCount, SpriteSheets.Sheet bodySheet, float... corners) {
        super(assets, game, spriteName, x, y, w, h, offNeg, offPos, stateType, chips, corners);
        this.deadState = deadState;
        this.burnState = burnState;
        frames = sheet.row(assets, frameCount);
        bodyFrame = bodySheet.frame(assets);
    }

    // ---- the hooks: where the eight differ ----------------------------------------------------------------------------

    /** Draws {@code frame}, the dead frame or the body's, in the monster's own place and mirroring ({@link #drawSwung} for most). */
    protected abstract void drawBody(Batch batch, TextureRegion frame);
    /** Draws the death's puff (called once, with a level). */
    protected abstract void drawPoof();
    /** Enters a state: the state's clock and flames start again; the monster resets what else it keeps per state in {@link #entered}. */
    protected final void enter(S state) {
        current = state;
        stateClock = flameDue = 0;
        noticeStep = 0;
        entered();
    }
    /** What the monster keeps per state besides the clock, the flames and the notice step, put back on entering a state. */
    protected void entered() { }
    /** The seconds the fade runs on: since the kill, but the Owl and Magpie wait to land. */
    protected float fadeClock() { return deadClock; }
    /** Before the fall of a body: the Wolf slides on to the end of its lunge, the Spider's snapped thread fades. */
    protected void beforeFall(float dt) { }

    // ---- the frame ---------------------------------------------------------------------------------------------------

    @Override
    public void update(float dt) {
        if (!game.isGameStarted() || isRemoved()) return;
        updateBodyOrEnemy(dt);
    }

    /** The dead or burning monster's body, or else the living monster. */
    protected final void updateBodyOrEnemy(float dt) {
        if (current == deadState || current == burnState) updateBody(dt, current == deadState);
        else updateEnemy(dt);
    }

    // ---- the dead ----------------------------------------------------------------------------------------------------

    /** The dead monster's frame: the poof when due, the fall, then lying or burning. */
    private void updateBody(float dt, boolean lying) {
        deadClock += dt;
        if (!poofDone && deadClock >= POOF_DELAY) poof();
        beforeFall(dt);
        if (fall(dt)) return;
        if (!lying) { stateClock += dt; burn(dt, stateClock); }
        else { stateClock += dt; lie(dt); }
    }

    /** The death's poof, once. */
    protected final void poof() {
        poofDone = true;
        if (fx != null) drawPoof();
    }

    /** Sets the body up at the kill; the monster enters its dead state first. */
    protected final void startBody() {
        pendingRemoval = true;
        poofDone = false;
        startRemains();
        deadClock = 0;
        velocity.setZero();
    }

    /**
     * The body drawn: the dead frame ({@code dead}, the active one) cross-fades into {@link #bodyFrame} ({@link #bodyFade}), both
     * through {@link #drawBody}, tinted by {@link #charTint}; the batch colour is put back. Nothing allocates.
     */
    protected final void renderBody(Batch batch, TextureRegion dead) {
        float saved = batch.getPackedColor(), fade = bodyFade(), tint = charTint();
        if (fade < 1) { batch.setColor(tint, tint, tint, 1f - fade); drawBody(batch, dead); }
        if (fade > 0) { batch.setColor(tint, tint, tint, fade); drawBody(batch, bodyFrame); }
        batch.setPackedColor(saved);
    }

    /**
     * One frame of a body swung about {@code pivot} at the bottom of the frame, {@code lift} px up. Facing
     * left, this x puts the mirrored frame where Actor's mirror about {@link #pivotX()} puts it, so the pivot stays under the body either way.
     */
    protected final void drawSwung(Batch batch, TextureRegion frame, float width, float height, float pivot, float lift) {
        float drawX = facingRight ? position.x : position.x + SIDES * (pivotX() - pivot);
        drawSwung(batch, frame, drawX, width, height, pivot, height, lift);
    }

    /** The flip of a body falling onto its back: up and down over {@code seconds} from the kill, {@code lift} px at the top (D101). */
    protected final float flipLift(float seconds, float lift) { return deadClock < seconds ? lift * MathUtils.sin(MathUtils.PI * deadClock / seconds) : 0; }

    /**
     * How far the body has faded from the active {@code dead} frame into the body sheet: 0 at the kill, 1 once settled. It runs
     * on through a burn, so a body burnt early keeps its fade and its flip.
     */
    public final float bodyFade() {
        if (current != deadState && current != burnState) return 0;
        return Math.min(1f, Math.max(0f, (fadeClock() - BODY_FADE_DELAY) / BODY_FADE_SECONDS));
    }

    /** The tint of a body: white, and while it burns from white to the char of the burn. */
    protected final float charTint() { return current != burnState ? 1f : charAt(stateClock); }

    @Override
    public void crumble() {
        if (isRemains() && !poofDone) poof(); // crumbled before the poof was due: the kill's poof still plays, with the crumble
        super.crumble();
    }

    @Override
    protected void ignite() {
        if (!poofDone) poof(); // burnt before the poof was due: the kill's poof still plays, under the flames
        enter(burnState);
    }
}
