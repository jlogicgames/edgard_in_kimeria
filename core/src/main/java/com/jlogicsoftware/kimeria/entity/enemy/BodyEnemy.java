package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.SpriteSheets;

import java.util.List;

/**
 * A monster that leaves a body (D101, #977): Beetle, Hedgehog, Snail, Spider, Wolf, Owl, Magpie and FlyingBeetle. Alive, it is a
 * state machine of its own; this class holds the pieces two or more of them do alike, for a monster to call: the calm start, the
 * turn to the hero, the notice, the warning, the walk over its range and the load-time check of the ground under it ({@link Walker}).
 * Killed, it falls and lies as a harmless body; a hard one sways when an actor comes near, a stomp or the sword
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
    static final String DEATH_SOUND = "bounce";
    private static final int SIDES = 2;
    /** A straight line of sight or fire is traced in steps this long (px). */
    static final float TRACE_STEP = 2;
    private static final float FLIP_SECONDS = .2f;

    /** The monster's strip, and the body sheet's cell, which the active {@code dead} frame fades into. */
    protected final TextureRegion[] frames;
    private final SpriteSheets.Sheet sheet;
    private final TextureRegion bodyFrame;
    private final S deadState, burnState;
    /** Where its map placed it: a monster left behind comes back there. */
    protected final float spawnX, spawnY;
    /** Seconds in the state; the burn runs on it. */
    protected float stateClock;
    /** Seconds since the kill: the poof and the fades run on it, through a burn too. */
    protected float deadClock;
    protected boolean poofDone;
    /** The step of its notice's body language it is in (0 outside it; the Owl has none). */
    protected int noticeStep;
    /** Its walk draws two frames in turn: which of them, and how long that one has been drawn. */
    protected boolean walkFrame;
    private float frameClock;
    private final Rectangle traceScratch = new Rectangle();
    /** Its blow touched the hero this frame: {@link #landBite} harms him on the next one. */
    protected boolean bitePending;
    /** The length of its last warning, sampled once as that warning started. */
    protected float warningTotal;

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
        spawnX = x;
        spawnY = y;
        rangeNeg = x - offNeg * TILE_SIZE;
        rangePos = x + offPos * TILE_SIZE;
        this.sheet = sheet;
        frames = sheet.row(assets, frameCount);
        bodyFrame = bodySheet.frame(assets);
    }

    public final S state() { return current; }
    public final float warningTotal() { return warningTotal; }
    /** Seconds of that warning left while it is {@code warning} (0 outside it). */
    protected final float warningLeft(boolean warning) { return warning ? Math.max(0, warningTotal - stateClock) : 0; }
    /** The ends of the range its {@code position.x} stays in, for the load-time checks and tests. */
    public final float rangeNeg() { return rangeNeg; }
    public final float rangePos() { return rangePos; }

    // ---- the hooks: where the eight differ ----------------------------------------------------------------------------

    /** Draws {@code frame}, the dead frame or the body's, in the monster's own place and mirroring ({@link #drawSwung} for most). */
    protected abstract void drawBody(Batch batch, TextureRegion frame);
    /** Draws the death's puff (called once, with a level). */
    protected abstract void drawPoof();
    /** Enters a state: the state's clock and flames start again; the monster resets what else it keeps per state in {@link #entered}. */
    protected final void enter(S state) {
        current = state;
        stateClock = flameDue = frameClock = 0;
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

    // ---- the living: what two or more of them do alike; a monster calls the pieces it needs ---------------------------

    /** Calm where its map placed it, facing left: as it starts, and as one left behind comes back (D3, D6). */
    protected final void calmAtSpawn(S calm) {
        position.set(spawnX, spawnY);
        velocity.setZero();
        moveDirection = -1;
        facingRight = false;
        enter(calm);
    }

    /** It turns to the hero, judged by the middles of the bodies; returns that way, -1 or 1. */
    protected final float faceHero() {
        float way = directionToPlayer(facingRight ? 1 : -1);
        facingRight = way > 0;
        return way;
    }

    /** It has noticed the hero: its body language ({@code state}) starts, with its own call (D100). */
    protected final void startNotice(S state, String call) {
        enter(state);
        if (game.playSounds()) game.playSound(call);
    }

    /** One frame of the notice, its steps {@code seconds} long: {@link #noticeStep} follows its clock. True when it is over. */
    protected final boolean noticeOver(float[] seconds) {
        noticeStep = stepAt(stateClock, seconds);
        return stateClock >= totalOf(seconds);
    }

    /** The shared warning of {@code base} seconds, sampled once (D7), with the sound of its length; the monster has entered its wind-up. */
    protected final void startWarning(float base, String sound, String longSound) {
        warningTotal = warningSeconds(base);
        if (game.playSounds()) game.playSound(warningTotal > base ? longSound : sound);
    }

    /** True when it walks outwards at an end of its range. */
    protected final boolean atRangeEnd() {
        return (moveDirection < 0 && position.x <= rangeNeg) || (moveDirection > 0 && position.x >= rangePos);
    }

    /** Its pause at a range end is over: it turns round and walks on. */
    protected final void turnBack(S walk) {
        moveDirection = -moveDirection;
        facingRight = moveDirection > 0;
        enter(walk);
    }

    /** Its touch is harmless: what does kill is its own. */
    @Override public abstract void lethalZones(Zones out);

    /** Its blow of the last frame lands now: whatever killed it on that frame has already ended it, so the kill wins the tie (D93). */
    protected final void landBite() {
        if (!bitePending) return;
        bitePending = false;
        if (heroPresent()) player.collidedWithActor(false);
    }

    /** The x where a straight, level line from {@code from} ends: at the first solid, or {@code range} px out. It is {@code thick} px tall, its top at {@code top}. */
    protected final float lineEnd(float from, float top, boolean right, float range, float thick) {
        float dir = right ? 1 : -1;
        if (ground == null) return from + dir * range;
        for (float d = 0; d < range; d += TRACE_STEP) {
            float x = from + dir * d;
            if (ground.blocksObject(traceScratch.set(right ? x : x - thick, top, thick, thick), false)) return x;
        }
        return from + dir * range;
    }

    /** One frame of its walk as drawn, each of the two frames held {@code frameSeconds}. */
    protected final void animateWalk(float dt, float frameSeconds) {
        frameClock += dt;
        while (frameClock >= frameSeconds) { frameClock -= frameSeconds; walkFrame = !walkFrame; }
    }

    /** It walks on the way it is going, at {@code speed} px/s, facing that way. */
    protected final void walkOn(float dt, float speed, float frameSeconds) {
        facingRight = moveDirection > 0;
        velocity.x = moveDirection * speed;
        animateWalk(dt, frameSeconds);
    }

    /** One frame of a walker on its ground, by its {@code velocity.x}: never out of its range, against solids, down to the floor. */
    protected final void walkInRange(float dt) {
        position.x = MathUtils.clamp(position.x + velocity.x * dt, rangeNeg, rangePos);
        checkHorizontalCollisions(ground);
        applyGravity(dt);
        checkVerticalCollisions(ground, dt);
    }

    /**
     * The ground a walker needs, for its load-time check: its frame, the part of it that must have floor under it ({@code feetX} px in,
     * {@code feetWidth} wide) and the word for its gait.
     */
    protected record Walker(float frameWidth, float frameHeight, float feetX, float feetWidth, String gait) {
        /** A monster {@code w} by {@code h} at ({@code x}, {@code y}) with its range in tiles either way: null when it has its ground, else what is wrong. */
        String problem(float x, float y, float w, float h, float offNeg, float offPos, List<Rectangle> floors, Rectangle room) {
            String range = rangeProblem(w, h, offNeg, offPos);
            return range != null ? range : problem(x - offNeg * TILE_SIZE, x + offPos * TILE_SIZE, y + h, floors, room);
        }

        /** The same for one that walks from x {@code low} to {@code high} on the line {@code floor}: inside its room, on floor without gaps. */
        String problem(float low, float high, float floor, List<Rectangle> floors, Rectangle room) {
            if (low < room.x || high + frameWidth > room.x + room.width || floor - frameHeight < room.y || floor > room.y + room.height)
                return "has its range leaving the room";
            return gapless(floors, low + feetX, high + feetX + feetWidth, floor) ? null : "must " + gait + " on floor without gaps under its whole range";
        }
    }

    // ---- being killed ------------------------------------------------------------------------------------------------

    /** A fireball, a thrown stone or torch ({@code gotHit}) kills it in any state, a stomp with the bounce; touch is harmless. A monster that answers otherwise overrides it. */
    @Override
    public void collidedWithActor(boolean gotHit) {
        if (isDefeated()) return;
        if (!gotHit) {
            if (!stompedByPlayer()) return;
            player.velocity.y = -BOUNCE_HEIGHT;
        }
        setDefeated();
    }

    /** Killed: it stays as its body (D101). What else ends with the monster, it ends round this. */
    @Override
    protected void setDefeated() {
        enter(deadState);
        startBody();
        if (game.playSounds()) game.playSound(DEATH_SOUND);
    }

    @Override public boolean isRemains() { return current == deadState && !isRemoved(); }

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
     * One frame of a body swung about {@code pivot} at the bottom of the frame; as it fell onto its back it hopped {@code hop} px (0 for none). Facing
     * left, this x puts the mirrored frame where Actor's mirror about {@link #pivotX()} puts it, so the pivot stays under the body either way.
     */
    protected final void drawSwung(Batch batch, TextureRegion frame, float pivot, float hop) {
        float drawX = facingRight ? position.x : position.x + SIDES * (pivotX() - pivot);
        drawSwung(batch, frame, drawX, sheet.width(), sheet.height(), pivot, sheet.height(), flipLift(hop));
    }

    /** The flip of a body falling onto its back: up and down over {@value #FLIP_SECONDS} s from the kill, {@code lift} px at the top (D101). */
    protected final float flipLift(float lift) { return deadClock < FLIP_SECONDS ? lift * MathUtils.sin(MathUtils.PI * deadClock / FLIP_SECONDS) : 0; }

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
