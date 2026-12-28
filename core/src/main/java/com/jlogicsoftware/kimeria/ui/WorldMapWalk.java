package com.jlogicsoftware.kimeria.ui;

/**
 * The clock of the map between two levels (D318, #1220): the book comes up, a beat, the road to the next stop turns red, Edgard is
 * moved along it and stands; a boss's paper figure (D319) is put down while he stands on its stop, or taken off before he leaves it.
 * Then the map waits, for as long as the player looks: a fresh press closes the picture on his stop and leaves. A press during the walk
 * only finishes the walk; in the first {@link #PRESS_LOCK_SECONDS} none counts. With Instant text there is no dot by dot, no walk and no
 * closing: he stands on the new stop and a press leaves at once. A plain model: input is the game's and drawing is {@link WorldMap}'s.
 * Allocation free.
 */
public final class WorldMapWalk {
    public static final float FADE_SECONDS = 0.4f, ROAD_FROM = 0.7f, WALK_FROM = 1.4f, STAND_FROM = 3.2f, CLOSE_SECONDS = 0.4f,
        PRESS_LOCK_SECONDS = 0.3f;
    /** When a boss's figure is lifted on the way to its stop and on the way from it, and how long it is carried. */
    public static final float BOSS_ON_FROM = STAND_FROM, BOSS_OFF_FROM = FADE_SECONDS, BOSS_MOVE_SECONDS = 0.6f;
    /** From here everything has come to rest and the map waits. */
    public static final float WAIT_FROM = BOSS_ON_FROM + BOSS_MOVE_SECONDS;

    private final int from, to;
    private final boolean instant;
    /** The walk's clock, which stops at the wait, and the closing's, which runs from the press that leaves. */
    private float time, closing;
    private boolean leaving;

    /** The walk from stop {@code from}, the level just finished, along the leg that leads to stop {@code to}, the one after it. */
    public WorldMapWalk(int from, int to, boolean instant) {
        this.from = from;
        this.to = to;
        this.instant = instant;
    }

    public void update(float dt) {
        float step = Math.max(0f, dt);
        time = Math.min(waitFrom(), time + step);
        if (leaving) closing = Math.min(CLOSE_SECONDS, closing + step);
    }

    /** Whether the walk is over and the map waits for the press that leaves it. */
    public boolean waiting() { return !leaving && time >= waitFrom(); }

    /** A fresh press: finishes the walk, or leaves the map that waits. */
    public void press() {
        if (waiting()) leaving = true;
        else if (time >= PRESS_LOCK_SECONDS) time = waitFrom();
    }

    public boolean done() { return leaving && (instant || closing >= CLOSE_SECONDS); }
    public int from() { return from; }
    public int to() { return to; }
    public float time() { return time; }
    public boolean instant() { return instant; }
    private float waitFrom() { return instant ? PRESS_LOCK_SECONDS : WAIT_FROM; }

    /** How black the picture still is as the book comes up: 1 to 0. */
    public float fade() { return instant ? 0f : 1f - span(0f, FADE_SECONDS); }

    /** How much of the leg's road has turned red: 0 to 1. */
    public float road() { return instant ? 1f : span(ROAD_FROM, WALK_FROM); }

    /** How far along the leg Edgard is: 0 on the stop he leaves, 1 on the new one. */
    public float walked() { return instant ? 1f : span(WALK_FROM, STAND_FROM); }

    /** How far the picture has closed on the new stop: 0 open, 1 shut. */
    public float close() { return instant ? 0f : closing / CLOSE_SECONDS; }

    private float span(float start, float end) { return Math.max(0f, Math.min(1f, (time - start) / (end - start))); }
}
