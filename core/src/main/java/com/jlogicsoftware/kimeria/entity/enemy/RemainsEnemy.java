package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.entity.Hitbox;
import com.jlogicsoftware.kimeria.entity.Sway;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.physics.CollideBody;

/**
 * What a body does once a monster has left one (D101, #977), the same for every monster that does: it falls and lies, a stomp or the sword
 * crumbles it, a fireball or a torch burns it, and an actor passing sways it, while it falls as when it lies (#1055, D291). {@link BodyEnemy} adds the
 * poof, the fade into the body sheet and the burn state of eight monsters; {@link FallenEnemy} the death clip and the box of the bat, the
 * red mob and the yellow mob, which have none of those. What differs stays in the subclass as a small hook: {@link #bodyBox} (where the body
 * is), {@link #react} (a body that does not sway), {@link #settle}, {@link #finish}, {@link #ignite}.
 */
public abstract class RemainsEnemy<S extends Enum<S>> extends Enemy<S> implements CollideBody, Remains {
    /** The body reacts when an actor's body enters its box grown this many px left and right (D101). */
    public static final float NEAR_REACH = 6;
    /** The burn: the body darkens to {@link #CHAR_TINT} over the burn, with flames at this rate, then a wisp; it is gone at the end. */
    public static final float BURN_SECONDS = .3f;
    private static final float BURN_FLAMES_PER_SECOND = 70, CHAR_TINT = .15f;
    /** A hero falls onto the body when its feet were this close above the body's top on the previous frame (as a stomp). */
    private static final float LANDING_TOLERANCE = 2;
    private static final int SIDES = 2;
    /** D101: shared by every monster's body; the rocking is silent. */
    public static final String CRUMBLE_SOUND = "remains_crumble", BURN_SOUND = "remains_burn";

    /** The body's swing (D101). */
    protected final Sway swing = new Sway();
    protected final Rectangle heroScratch = new Rectangle();
    private final Rectangle nearScratch = new Rectangle(), moverScratch = new Rectangle();
    private final float[][] chips;
    protected boolean heroNear, moverNear;
    /** Flames due while it burns. */
    protected float flameDue;
    private boolean inQuickSand;
    private Escalator currentEscalator;

    /** @param chips the crumble chips, rgb triples of the monster's live palette */
    protected RemainsEnemy(Assets assets, GameContext game, String spriteName, float x, float y, float w, float h,
                           float offNeg, float offPos, Class<S> stateType, float[][] chips) {
        super(assets, game, spriteName, x, y, w, h, offNeg, offPos, stateType);
        this.chips = chips;
    }

    /** The body's swing now, in degrees (0 at rest; positive: its top leans right). */
    public float rockAngle() { return swing.angle(); }

    /** The box of the body in the unflipped frame, which a weapon or a stomp reaches, its bottom edge the floor line: the hitbox unless the monster has its own. */
    protected Hitbox bodyBox() { return hitbox; }

    /** The floor line the monster stands on: the bottom of its body. */
    public float floorY() { return position.y + bodyBox().offsetY + bodyBox().height; }
    /** The middle of the body, horizontally. */
    public float centreX() { return remainsInto(bodyScratch).x + bodyBox().width / 2f; }

    @Override public Rectangle remainsInto(Rectangle out) { return boundsInto(bodyBox(), out); }

    protected final boolean heroPresent() { return player != null && !player.isRemoved() && player.canLeaveRoom(); }

    // ---- the hooks: where the monsters differ -------------------------------------------------------------------------

    /** One step of the fall; the Owl and Magpie note their landing, the Wolf settles by its own legs. */
    protected void settle(float dt) {
        applyGravity(dt);
        checkVerticalCollisions(ground, dt);
    }
    /** The body is gone: at once, or later while something it threw still flies (Snail, Magpie). */
    protected void finish() { removeFromParent(); }
    /** An actor arrives beside the body, moving {@code direction} (+1 right, -1 left): it sways; a mob's twitches, the Wolf's lies still. */
    protected void react(float direction) { swing.push(direction); }
    /** A fire reaches the body: it starts to burn (the burn's clock and flames start again). */
    protected abstract void ignite();

    /** The sword: on the body it crumbles it (D101); on the living it {@link #strike}s. */
    @Override
    public final void hitBySword() {
        if (isRemains()) crumble();
        else strike();
    }

    /** The sword on a monster that lives: the base class's kill with the light spray of D65, unless the monster answers it otherwise. */
    protected void strike() { super.hitBySword(); }

    // ---- the dead ----------------------------------------------------------------------------------------------------

    /** It falls and settles on the surface under it, like any enemy; one that falls below the room, over a pit, is gone. True when it is. */
    protected final boolean fall(float dt) {
        if (ground == null) return false;
        velocity.x = 0;
        settle(dt);
        Rectangle room = ground.bounds();
        if (position.y <= room.y + room.height) return false;
        finish();
        return true;
    }

    /** The body falling or lying (D101): a stomp, the pushes of whoever passes, and its sway. */
    protected final void lie(float dt) {
        if (heroPresent() && stompedOn()) { player.velocity.y = -BOUNCE_HEIGHT; crumble(); return; } // the normal bounce, and it crumbles
        boolean near = heroPresent() && grownBox().overlaps(player.hitboxBoundsInto(heroScratch));
        if (near && !heroNear) react(heroDirection());
        heroNear = near;
        // D119: anyone moving through the body moves it, not only the hero (monsters, the boss).
        Enemy<?> mover = Remains.moverNear(ground, this, grownBox(), moverScratch);
        if (mover != null && !moverNear) react(Math.signum(mover.velocity.x));
        moverNear = mover != null;
        swing.update(dt);
    }

    /** The body's box grown {@link #NEAR_REACH} left and right, in {@code nearScratch}. */
    private Rectangle grownBox() {
        Rectangle body = remainsInto(nearScratch);
        body.set(body.x - NEAR_REACH, body.y, body.width + SIDES * NEAR_REACH, body.height);
        return body;
    }

    /** A stomp, checked every frame on its own: the hero's body touches the body while falling, its feet above the body's top on the previous frame. */
    private boolean stompedOn() {
        Rectangle body = remainsInto(nearScratch);
        return body.overlaps(player.hitboxBoundsInto(heroScratch)) && player.velocity.y > 0
            && player.previousFeetY() <= body.y + LANDING_TOLERANCE;
    }

    /** The way the hero moves, or away from the body when he stands still. */
    private float heroDirection() {
        Rectangle hero = player.hitboxBoundsInto(heroScratch);
        return player.velocity.x != 0 ? Math.signum(player.velocity.x) : hero.x + hero.width / 2f < centreX() ? 1 : -1;
    }

    /** The body burning, {@code clock} seconds into the burn: flames at a steady rate, then a wisp, then it is gone. */
    protected final void burn(float dt, float clock) {
        float cx = centreX(), floor = floorY();
        flameDue += BURN_FLAMES_PER_SECOND * dt;
        while (flameDue >= 1) { flameDue -= 1; if (fx != null) fx.remains.burnFlame(cx, floor); }
        if (clock >= BURN_SECONDS) {
            if (fx != null) fx.remains.burnOut(cx, floor);
            finish();
        }
    }

    /**
     * One frame of the body swung about {@code pivot} at {@code floor}, its floor line in the frame, rolling on the {@code corners} of its drawing
     * ({@link Sway#lift}) and {@code lift} px higher still. Facing left the frame is mirrored about the pivot by a negative scale, which is where
     * Actor mirrors a live frame when {@code x} puts the pivot there.
     */
    protected final void drawSwung(Batch batch, TextureRegion frame, float x, float width, float height, float pivot, float floor, float[] corners, float lift) {
        float side = facingRight ? 1 : -1;
        batch.draw(frame, x, position.y - lift - swing.lift(corners, side), pivot, floor, width, height, side, 1, swing.angle());
    }

    /** The tint of a body {@code clock} seconds into its burn: from white to {@link #CHAR_TINT} over the burn. */
    protected static float charAt(float clock) { return 1f - (1f - CHAR_TINT) * Math.min(1f, clock / BURN_SECONDS); }

    @Override
    public void crumble() {
        if (!isRemains()) return;
        if (fx != null) fx.remains.crumble(centreX(), floorY(), chips);
        if (game.playSounds()) game.playSound(CRUMBLE_SOUND);
        finish();
    }

    @Override
    public void burnUp() {
        if (!isRemains()) return;
        ignite();
        if (fx != null) fx.remains.burnGlow(centreX(), floorY(), BURN_SECONDS);
        if (game.playSounds()) game.playSound(BURN_SOUND);
    }

    @Override public Hitbox hitbox() { return hitbox; }
    @Override public boolean isInQuickSand() { return inQuickSand; }
    @Override public void setInQuickSand(boolean value) { inQuickSand = value; }
    @Override public Escalator currentEscalator() { return currentEscalator; }
    @Override public void setCurrentEscalator(Escalator escalator) { currentEscalator = escalator; }
}
