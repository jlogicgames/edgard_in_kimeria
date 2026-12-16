package com.jlogicsoftware.kimeria.entity;

/** What the sweep of {@code physics.CollideBody} asks of a body that carries or stops an actor: a collision block, a lift or a falling platform. */
public interface Collidable {
    float getX();

    float getY();

    float getWidth();

    float getHeight();

    /** Quicksand, a wall and a switched-off solid are a {@code CollisionBlock}'s alone. */
    default boolean isQuickSand() { return false; }

    boolean isPlatform();

    default boolean isWall() { return false; }

    default boolean isActive() { return true; }

    /** True for a lift alone. */
    default boolean isEscalator() { return false; }
}
