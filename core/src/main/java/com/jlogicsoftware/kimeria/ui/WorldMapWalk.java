package com.jlogicsoftware.kimeria.ui;

/**
 * The clock of the map between two levels (D318): the book comes up, a beat, the road to the next stop turns red, Edgard is moved
 * along it, he stands, and the picture closes on his stop. A boss's paper figure (D319) is put down while he stands on its stop, or
 * taken off before he leaves it. It ends by itself; a fresh press leaves it at once, but for the first
 * {@link #PRESS_LOCK_SECONDS}. With Instant text there is no dot by dot and no walk: he stands on the new stop for
 * {@link #INSTANT_SECONDS}. A plain model: input is the game's and drawing is {@link WorldMap}'s. Allocation free.
 */
public final class WorldMapWalk {
    public static final float FADE_SECONDS = 0.4f, ROAD_FROM = 0.7f, WALK_FROM = 1.4f, STAND_FROM = 3.2f, CLOSE_FROM = 4.1f,
        SECONDS = 4.5f, INSTANT_SECONDS = 1.5f, PRESS_LOCK_SECONDS = 0.3f;
    /** When a boss's figure is lifted on the way to its stop and on the way from it, and how long it is carried. */
    public static final float BOSS_ON_FROM = STAND_FROM, BOSS_OFF_FROM = FADE_SECONDS, BOSS_MOVE_SECONDS = 0.6f;

    private final int from, to;
    private final boolean instant;
    private float time;
    private boolean left;

    /** The walk from stop {@code from}, the level just finished, along the leg that leads to stop {@code to}, the one after it. */
    public WorldMapWalk(int from, int to, boolean instant) {
        this.from = from;
        this.to = to;
        this.instant = instant;
    }

    public void update(float dt) { time = Math.min(seconds(), time + Math.max(0f, dt)); }

    /** Whether a press would leave the map now. */
    public boolean ready() { return time >= PRESS_LOCK_SECONDS; }

    /** A fresh press: true when it left the map. */
    public boolean leave() {
        if (!ready()) return false;
        left = true;
        return true;
    }

    public boolean done() { return left || time >= seconds(); }
    public int from() { return from; }
    public int to() { return to; }
    public float time() { return time; }
    public boolean instant() { return instant; }
    private float seconds() { return instant ? INSTANT_SECONDS : SECONDS; }

    /** How black the picture still is as the book comes up: 1 to 0. */
    public float fade() { return instant ? 0f : 1f - span(0f, FADE_SECONDS); }

    /** How much of the leg's road has turned red: 0 to 1. */
    public float road() { return instant ? 1f : span(ROAD_FROM, WALK_FROM); }

    /** How far along the leg Edgard is: 0 on the stop he leaves, 1 on the new one. */
    public float walked() { return instant ? 1f : span(WALK_FROM, STAND_FROM); }

    /** How far the picture has closed on the new stop: 0 open, 1 shut. */
    public float close() { return instant ? 0f : span(CLOSE_FROM, SECONDS); }

    private float span(float start, float end) { return Math.max(0f, Math.min(1f, (time - start) / (end - start))); }
}
