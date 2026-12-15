package com.jlogicsoftware.kimeria.entity;

/** Port of Dart's {@code Collidable} interface, used by the AABB sweep in {@link CollideMixin}. */
public interface Collidable {
    float getX();

    float getY();

    float getWidth();

    float getHeight();

    /** The answers most colliders give (not quicksand, not a wall, not a lift, active); a class overrides only where it differs. */
    default boolean isQuickSand() { return false; }

    boolean isPlatform();

    default boolean isWall() { return false; }

    default boolean isActive() { return true; }

    default boolean isEscalator() { return false; }
}
