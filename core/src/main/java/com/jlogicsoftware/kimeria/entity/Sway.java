package com.jlogicsoftware.kimeria.entity;

import com.badlogic.gdx.math.MathUtils;

/**
 * The sway of whatever an actor brushes past (#1055, D291): one damped swing about the bottom, shared by every small monster's body (D101) and the
 * flowers (D202). A push starts it the way the actor moves; it dies away on its own. Reactive, not an idle animation (D76), and silent: without
 * a passer the angle is exactly 0. Plain fields, no allocation.
 */
public final class Sway {
    /** A push adds this much swing, in degrees (its first peak is 24.9 after the damping); the swing never exceeds the second. */
    public static final float KICK_DEGREES = 30, MAX_DEGREES = 36;
    /** Swings a second, and how fast they die away; under {@code REST_DEGREES} (a body's tips move by 0.1 px) it stops, 3.5 s after a push. */
    private static final float HZ = 1.8f, DECAY = 1.2f, REST_DEGREES = .3f;
    private static final float OMEGA = MathUtils.PI2 * HZ, REST_SPEED = REST_DEGREES * OMEGA;
    private static final int TWO = 2;

    private final float scale;
    private float angle, speed;

    /** The whole swing. */
    public Sway() { this(1); }

    /** @param scale the share of the swing this thing takes: of the push and of the largest angle */
    public Sway(float scale) { this.scale = scale; }

    /** The swing now, in degrees (0 at rest; positive: the top leans right). */
    public float angle() { return angle; }

    /** True from a push until it has died away. */
    public boolean moving() { return angle != 0 || speed != 0; }

    /** A push the way {@code direction} (+1 right, -1 left) points; it adds to a swing under way. */
    public void push(float direction) { speed += direction * KICK_DEGREES * scale * OMEGA; }

    /** One step of the damped swing (semi-implicit Euler, stable at every frame rate the game runs). */
    public void update(float dt) {
        float max = MAX_DEGREES * scale;
        speed += (-OMEGA * OMEGA * angle - TWO * DECAY * speed) * dt;
        angle += speed * dt;
        if (angle > max) { angle = max; speed = 0; }
        else if (angle < -max) { angle = -max; speed = 0; }
        if (Math.abs(angle) < REST_DEGREES && Math.abs(speed) < REST_SPEED) reset();
    }

    /**
     * How far (px) a thing swung now must be lifted so that it rolls on its lowest corner: none under the floor, none above it.
     * {@code corners}: the low corners of the drawing, pairs of x from the pivot and height above the floor line; {@code side} is -1 when the
     * drawing is mirrored about the pivot, else 1.
     */
    public float lift(float[] corners, float side) {
        float sin = MathUtils.sinDeg(angle), cos = MathUtils.cosDeg(angle), lift = 0;
        for (int i = 0; i < corners.length; i += TWO) lift = Math.max(lift, corners[i] * side * sin - corners[i + 1] * cos);
        return lift;
    }

    public void reset() { angle = speed = 0; }
}
