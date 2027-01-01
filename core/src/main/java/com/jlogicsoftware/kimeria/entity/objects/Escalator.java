package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.entity.Actor;
import com.jlogicsoftware.kimeria.entity.Collidable;
import com.jlogicsoftware.kimeria.entity.Restorable;
import com.jlogicsoftware.kimeria.entity.items.LeverDriven;

/** Port of Dart's {@code Escalator}: a moving platform that can be paused by a lever ({@link LeverDriven}). */
public class Escalator extends Actor<Escalator.State> implements Collidable, LeverDriven, Restorable<Escalator.Snapshot> {
    public enum State {IDLE, RUN}

    private static final float TILE_SIZE = 32f;
    /**
     * Native sprite height (see the frame-size comment in the constructor).
     * The Tiled object's own height (16px) is the collision footprint, not
     * the sprite size -- stretching an 8px-tall frame to fill it distorted
     * the art, so the sprite is drawn at its native size instead, hung from
     * the footprint's top by {@link #SURFACE_ROW}.
     */
    private static final float VISUAL_HEIGHT = 8f;
    /** The sheets (tools/sprite_layouts.py): 32 px frames, 64 px ones for a wide lift, and the running rope's eight. */
    private static final int FRAME = 32, WIDE_FRAME = 64, FRAME_HEIGHT = 8, RUN_FRAMES = 8;
    private static final float FRAME_SECONDS = 0.05f;
    /**
     * The frame's row, from its top, of the plank's top face (the straw walk cue). It is drawn on the footprint's top, the
     * line a rider stands on, so the sprite starts this many px higher; centred in the footprint, the hero floated 6 px over it.
     */
    static final int SURFACE_ROW = 2;

    public final boolean isVertical;
    private final float offNeg, offPos;
    private final float moveSpeed;
    private final String targetId;
    private float rangeNeg, rangePos;
    private int moveDirection = 1;
    private boolean active = true;
    /** What the lever says; {@link #isRunning} follows when the light has come (D332). */
    private boolean switchedOn;
    /** Run in the frame it turns at an end of its way (#1218), but not when it only sets off from the end it was placed at. */
    private Runnable onTurn = () -> { };
    private boolean travelled;

    public Escalator(Assets assets, float x, float y, float w, float h,
                      boolean isVertical, float offNeg, float offPos, String targetId, boolean running) {
        this(assets, x, y, w, h, isVertical, offNeg, offPos, targetId, running, false);
    }

    /**
     * {@code startNeg} (map property, #960): it first moves toward its {@code offNeg} end, left or up, so a platform can come to
     * meet the hero from inside its range. Without it every platform first moves toward {@code offPos}.
     */
    public Escalator(Assets assets, float x, float y, float w, float h,
                      boolean isVertical, float offNeg, float offPos, String targetId, boolean running, boolean startNeg) {
        super(x, y, w, h, State.class);
        if (startNeg) {
            moveDirection = -1;
            facingRight = isVertical; // as after a turn: a platform moving left is mirrored
        }
        this.isVertical = isVertical;
        this.offNeg = offNeg;
        this.offPos = offPos;
        this.moveSpeed = 50f;
        this.targetId = targetId == null ? "" : targetId;

        if (isVertical) {
            rangeNeg = y - offNeg * TILE_SIZE;
            rangePos = y + offPos * TILE_SIZE;
        } else {
            rangeNeg = x - offNeg * TILE_SIZE;
            rangePos = x + offPos * TILE_SIZE;
        }

        // Filenames deliberately have no spaces or parentheses: the gdx-teavm
        // dev server 404s on percent-encoded paths, which broke the web build.
        // The sheets are 8px tall, one row (off: one frame, on: 8), not the 16px the
        // original Dart code assumed. A 64 px lift has sheets of its own (D325): one log, not two end to end.
        boolean wide = w == WIDE_FRAME;
        int frameWidth = wide ? WIDE_FRAME : FRAME;
        putAnimation(State.IDLE, assets.animation(wide ? "images/objects/GreyOffWide.png" : "images/objects/GreyOff.png",
            1, FRAME_SECONDS, frameWidth, FRAME_HEIGHT, 0, 0, 1), true);
        putAnimation(State.RUN, assets.animation(wide ? "images/objects/GreyOnWide.png" : "images/objects/GreyOn.png",
            RUN_FRAMES, FRAME_SECONDS, frameWidth, FRAME_HEIGHT, 0, 0, RUN_FRAMES), true);
        switchedOn = running;
        setState(running ? State.RUN : State.IDLE);
    }

    /**
     * A platform moved by another object, never on its own (the forest boss's lift, {@link BossLift}, D174): it carries riders
     * as every escalator does and draws nothing here; the subclass moves and draws it.
     */
    protected Escalator(float x, float y, float w, float h) {
        super(x, y, w, h, State.class);
        isVertical = true;
        offNeg = offPos = 0;
        moveSpeed = 0;
        targetId = "";
        rangeNeg = rangePos = y;
        current = State.IDLE;
    }

    /** The whole area an escalator authored at these bounds passes through, for load-time checks (D145). */
    public static Rectangle travel(float x, float y, float w, float h, boolean vertical, float offNeg, float offPos) {
        float back = offNeg * TILE_SIZE, length = back + offPos * TILE_SIZE;
        return vertical ? new Rectangle(x, y - back, w, h + length) : new Rectangle(x - back, y, w + length, h);
    }

    public void setOnTurn(Runnable onTurn) { this.onTurn = onTurn; }

    /** What its lever shows: on from the pull, though the lift sets off a moment later. */
    public boolean isSwitchedOn() { return switchedOn; }

    public boolean isRunning() {
        return current == State.RUN;
    }

    /** (1,0)/(−1,0) for horizontal escalators, (0,1)/(0,−1) for vertical ones, (0,0) while stopped. */
    public Vector2 currentMoveDirection() {
        if (!isRunning()) return new Vector2();
        return isVertical ? new Vector2(0, moveDirection) : new Vector2(moveDirection, 0);
    }

    /** Horizontal speed it carries a rider at (px/s): zero while stopped or vertical. Allocation-free, called every frame while riding. */
    public float riderVelocityX() {
        return isRunning() && !isVertical ? moveDirection * pace() : 0f;
    }

    /** Its speed at this moment, px/s; a log of the Swamp changes it. */
    protected float pace() { return moveSpeed; }

    public float moveSpeed() {
        return moveSpeed;
    }

    public record Snapshot(float x, float y, int direction, boolean facingRight,
                           State state, boolean active, float animationTime, boolean removed) { }

    @Override public Snapshot snapshot() {
        return new Snapshot(position.x, position.y, moveDirection, facingRight, switchedOn ? State.RUN : State.IDLE,
            active, animationTime(), removed);
    }

    @Override public void restore(Snapshot snapshot) {
        position.set(snapshot.x(), snapshot.y());
        moveDirection = snapshot.direction();
        facingRight = snapshot.facingRight();
        switchedOn = snapshot.state() == State.RUN;
        setState(snapshot.state());
        active = snapshot.active();
        restoreAnimationTime(snapshot.animationTime());
        removed = snapshot.removed();
    }

    @Override
    public void update(float dt) {
        if (current == State.RUN) {
            if (isVertical) {
                moveVertically(dt);
            } else {
                moveHorizontally(dt);
            }
        }
        tickAnimation(dt);
    }

    private void moveVertically(float dt) {
        int before = moveDirection;
        if (position.y >= rangePos) {
            moveDirection = -1;
        } else if (position.y <= rangeNeg) {
            moveDirection = 1;
        }
        reportTurn(before);
        position.y += moveDirection * pace() * dt;
    }

    private void moveHorizontally(float dt) {
        int before = moveDirection;
        if (position.x >= rangePos) {
            moveDirection = -1;
            facingRight = false; // set, not flipped: a lift starts at one of its ends, where a flip mirrored it for good (D325)
        } else if (position.x <= rangeNeg) {
            moveDirection = 1;
            facingRight = true;
        }
        reportTurn(before);
        position.x += moveDirection * pace() * dt;
    }

    private void reportTurn(int before) {
        if (travelled && moveDirection != before) onTurn.run();
        travelled = true;
    }

    @Override public void command() { switchedOn = !switchedOn; }

    @Override public boolean begin() {
        if (switchedOn == (current == State.RUN)) return false;
        setState(switchedOn ? State.RUN : State.IDLE);
        return true;
    }

    @Override public boolean moving() { return isRunning(); }

    @Override
    public void render(Batch batch) {
        Animation<TextureRegion> anim = animations.get(current);
        if (anim == null) return;
        TextureRegion frame = anim.getKeyFrame(stateTime);
        float drawY = position.y - SURFACE_ROW;
        batch.draw(frame, facingRight ? position.x : position.x + size.x, drawY, facingRight ? size.x : -size.x, VISUAL_HEIGHT);
    }

    @Override
    public String getTargetId() {
        return targetId;
    }

    @Override
    public boolean isPlatform() {
        // Deliberately not "false" like the original: that made
        // CollisionUtils.checkCollision test the rider's TOP edge against
        // this escalator's Y band (much shorter than the rider is tall)
        // instead of a normal one-way "feet on top" contact test, which
        // dropped and regained contact almost every frame while riding --
        // visible as a jitter, worse the faster the escalator moves.
        // Treating it as a platform gets the same feet-based check (and its
        // catch-up margin for a fast-moving surface) already proven to work
        // for FallingPlatform.
        return true;
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public boolean isEscalator() {
        return true;
    }
}
