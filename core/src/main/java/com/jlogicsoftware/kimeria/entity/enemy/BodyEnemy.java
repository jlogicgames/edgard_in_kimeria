package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.entity.Hitbox;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.physics.CollideBody;
import com.jlogicsoftware.kimeria.world.Level;

/**
 * The body machine of a monster that leaves a body (D101, #977): Beetle, Hedgehog, Snail, Spider, Wolf, Owl, Magpie and
 * FlyingBeetle. Killed, it falls and lies as a harmless body; it rocks (twitches) when an actor comes near, a stomp or the sword
 * crumbles it, a fireball or a torch burns it. What is the same in all eight lives here; what differs stays in the monster as a small
 * hook: where its puff is drawn ({@link #drawPoof}), when it answers ({@link #answers}, {@link #rocks}), how it falls
 * ({@link #settle}), when it is gone ({@link #finish}), what an actor's arrival does to it ({@link #react}, {@link #rest}).
 * The monster's own {@code update} calls {@link #updateBody} once it is dead or burning; the bat, the red mob and the yellow mob
 * keep to {@link FallenEnemy}.
 */
public abstract class BodyEnemy<S extends Enum<S>> extends Enemy<S> implements CollideBody, Remains {
    /** The death's poof starts this long after the hit, once the fireball's own flash is spent; a crumble or a burn before it plays it at once. */
    public static final float POOF_DELAY = .08f;
    /** The body reacts when an actor's body enters its box grown this many px left and right (D101). */
    public static final float NEAR_REACH = 6;
    /** The burn: the body darkens to {@link #CHAR_TINT} over the burn, with flames at this rate, then a wisp; it is gone at the end. */
    public static final float BURN_SECONDS = .3f;
    private static final float BURN_FLAMES_PER_SECOND = 70, CHAR_TINT = .15f;
    /** The active {@code dead} frame holds this long, then cross-fades into the body sheet over the second (D101; the same live palette since D117). */
    public static final float BODY_FADE_DELAY = .3f, BODY_FADE_SECONDS = .6f;
    /** A hero falls onto the body when its feet were this close above the body's top on the previous frame (as a stomp). */
    private static final float LANDING_TOLERANCE = 2;
    private static final int SIDES = 2;
    /** D101: shared by every monster's body; the rocking is silent. */
    public static final String CRUMBLE_SOUND = "remains_crumble", BURN_SOUND = "remains_burn";

    protected Level level;
    /** The body sheet's cell, the frame the active {@code dead} frame fades into; the monster loads it in its constructor. */
    protected TextureRegion bodyFrame;
    /** The body's swing (D101). */
    protected final RemainsSwing swing = new RemainsSwing();
    protected final Rectangle heroScratch = new Rectangle();
    private final Rectangle nearScratch = new Rectangle(), moverScratch = new Rectangle();
    private final float[][] chips;
    private final S deadState, burnState;
    /** Seconds in the state; the burn runs on it. */
    protected float stateClock;
    /** Seconds since the kill: the poof and the fades run on it, through a burn too. */
    protected float deadClock;
    protected boolean heroNear, moverNear, poofDone;
    /** The step of its notice's body language it is in (0 outside it; the Owl has none). */
    protected int noticeStep;
    /** Flames due while it burns. */
    protected float flameDue;
    private boolean inQuickSand;
    private Escalator currentEscalator;

    /** @param deadState the state of a body lying or falling, {@code burnState} that of a burning one; @param chips the crumble chips, rgb triples of the monster's live palette */
    protected BodyEnemy(Assets assets, GameContext game, String spriteName, float x, float y, float w, float h,
                        float offNeg, float offPos, Class<S> stateType, S deadState, S burnState, float[][] chips) {
        super(assets, game, spriteName, x, y, w, h, offNeg, offPos, stateType);
        this.chips = chips;
        this.deadState = deadState;
        this.burnState = burnState;
    }

    public void setLevel(Level level) { this.level = level; }

    /** The body's swing now, in degrees (0 at rest; positive: its top leans right). */
    public float rockAngle() { return swing.angle(); }

    /** The floor line the monster stands on: the bottom of its body. */
    public float floorY() { return position.y + hitbox.offsetY + hitbox.height; }
    /** The middle of the body, horizontally. */
    public float centreX() { return hitboxBoundsInto(bodyScratch).x + hitbox.width / 2f; }

    protected final boolean heroPresent() { return player != null && !player.isRemoved() && player.canLeaveRoom(); }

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
    /** False while nothing about the body answers yet (Owl, Magpie: until it has landed): no clock, no stomp, no rock. */
    protected boolean answers() { return true; }
    /** False while the body only takes a stomp and a push does not rock it (FlyingBeetle: until it rests on a surface). */
    protected boolean rocks() { return true; }
    /** One step of the fall; the Owl and Magpie note their landing, the Wolf settles by its own legs. */
    protected void settle(float dt) {
        applyGravity(dt);
        checkVerticalCollisions(level, dt);
    }
    /** Before the fall of a body: the Wolf slides on to the end of its lunge. */
    protected void slide(float dt) { }
    /** The body is gone: at once, or later while something it threw still flies (Snail, Magpie). */
    protected void finish() { removeFromParent(); }
    /** An actor arrives beside the body, moving {@code direction} (+1 right, -1 left): it rocks; the Wolf twitches. */
    protected void react(float direction) { swing.push(direction); }
    /** The body's reaction goes on one step. */
    protected void rest(float dt) { swing.update(dt); }

    /** The sword: on the body it crumbles it (D101); on the living it {@link #strike}s. */
    @Override
    public final void hitBySword(Level level) {
        if (isRemains()) crumble();
        else strike(level);
    }

    /** The sword on a monster that lives: the base class's kill with the light spray of D65, unless the monster answers it otherwise. */
    protected void strike(Level level) { super.hitBySword(level); }

    // ---- the dead ----------------------------------------------------------------------------------------------------

    /** The dead monster's frame: the poof when due, the fall, then lying or burning. Called by the monster's {@code update}. */
    protected final void updateBody(float dt, boolean lying) {
        deadClock += dt;
        if (!poofDone && deadClock >= POOF_DELAY) poof();
        slide(dt);
        if (fall(dt)) return;
        if (lying) lie(dt);
        else burn(dt);
    }

    /** The death's poof, once. */
    protected final void poof() {
        poofDone = true;
        if (level != null) drawPoof();
    }

    /** Sets the body up at the kill; the monster enters its dead state first. */
    protected final void startBody() {
        pendingRemoval = true;
        poofDone = heroNear = moverNear = false;
        swing.reset();
        deadClock = 0;
        velocity.setZero();
    }

    /** It falls and settles on the surface under it, like any enemy; one that falls below the room, over a pit, is gone. True when it is. */
    private boolean fall(float dt) {
        if (level == null) return false;
        velocity.x = 0;
        settle(dt);
        Rectangle room = level.currentRoomBounds();
        if (position.y <= room.y + room.height) return false;
        finish();
        return true;
    }

    /** The body lying (D101): a stomp, the pushes of whoever passes, and its reaction. */
    private void lie(float dt) {
        if (!answers()) return;
        stateClock += dt;
        if (heroPresent() && stompedOn()) { player.velocity.y = -BOUNCE_HEIGHT; crumble(); return; } // the normal bounce, and it crumbles
        if (!rocks()) return;
        boolean near = heroPresent() && grownBox().overlaps(player.hitboxBoundsInto(heroScratch));
        if (near && !heroNear) react(heroDirection());
        heroNear = near;
        // D119: anyone moving through the body moves it, not only the hero (monsters, the boss).
        Enemy<?> mover = Remains.moverNear(level, this, grownBox(), moverScratch);
        if (mover != null && !moverNear) react(Math.signum(mover.velocity.x));
        moverNear = mover != null;
        rest(dt);
    }

    /** The body's box grown {@link #NEAR_REACH} left and right, in {@code nearScratch}. */
    private Rectangle grownBox() {
        Rectangle body = hitboxBoundsInto(nearScratch);
        body.set(body.x - NEAR_REACH, body.y, body.width + SIDES * NEAR_REACH, body.height);
        return body;
    }

    /** A stomp, checked every frame on its own: the hero's body touches the body while falling, its feet above the body's top on the previous frame. */
    private boolean stompedOn() {
        Rectangle body = hitboxBoundsInto(nearScratch);
        return body.overlaps(player.hitboxBoundsInto(heroScratch)) && player.velocity.y > 0
            && player.previousFeetY() <= body.y + LANDING_TOLERANCE;
    }

    /** The way the hero moves, or away from the body when he stands still. */
    private float heroDirection() {
        Rectangle hero = player.hitboxBoundsInto(heroScratch);
        return player.velocity.x != 0 ? Math.signum(player.velocity.x) : hero.x + hero.width / 2f < centreX() ? 1 : -1;
    }

    /** The body burning: flames at a steady rate while it darkens, then a wisp, then it is gone. */
    private void burn(float dt) {
        stateClock += dt;
        float cx = centreX(), floor = floorY();
        flameDue += BURN_FLAMES_PER_SECOND * dt;
        while (flameDue >= 1) { flameDue -= 1; if (level != null) level.remainsFx().burnFlame(cx, floor); }
        if (stateClock >= BURN_SECONDS) {
            if (level != null) level.remainsFx().burnOut(cx, floor);
            finish();
        }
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
     * One frame of a body swung about {@code pivot} at the bottom of the frame ({@link #swing}), {@code lift} px up. Facing left the
     * frame is mirrored about its origin by a negative scale; this x puts it where Actor's mirror about {@link #pivotX()} puts it, so the
     * pivot stays under the body either way.
     */
    protected final void drawSwung(Batch batch, TextureRegion frame, float width, float height, float pivot, float lift) {
        float drawX = facingRight ? position.x : position.x + SIDES * (pivotX() - pivot);
        batch.draw(frame, drawX, position.y - lift, pivot, height, width, height, facingRight ? 1 : -1, 1, swing.angle());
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

    /** The tint of a body: white, and while it burns from white to {@link #CHAR_TINT} over the burn. */
    protected final float charTint() { return current != burnState ? 1f : 1f - (1f - CHAR_TINT) * Math.min(1f, stateClock / BURN_SECONDS); }

    @Override public Rectangle remainsInto(Rectangle out) { return hitboxBoundsInto(out); }

    @Override
    public void crumble() {
        if (!isRemains()) return;
        if (!poofDone) poof(); // crumbled before the poof was due: the kill's poof still plays, with the crumble
        if (level != null) level.remainsFx().crumble(centreX(), floorY(), chips);
        if (game.playSounds()) game.playSound(CRUMBLE_SOUND);
        finish();
    }

    @Override
    public void burnUp() {
        if (!isRemains()) return;
        if (!poofDone) poof(); // burnt before the poof was due: the kill's poof still plays, under the flames
        enter(burnState);
        if (level != null) level.remainsFx().burnGlow(centreX(), floorY(), BURN_SECONDS);
        if (game.playSounds()) game.playSound(BURN_SOUND);
    }

    @Override public Hitbox hitbox() { return hitbox; }
    @Override public boolean isInQuickSand() { return inQuickSand; }
    @Override public void setInQuickSand(boolean value) { inQuickSand = value; }
    @Override public Escalator currentEscalator() { return currentEscalator; }
    @Override public void setCurrentEscalator(Escalator escalator) { currentEscalator = escalator; }
}
