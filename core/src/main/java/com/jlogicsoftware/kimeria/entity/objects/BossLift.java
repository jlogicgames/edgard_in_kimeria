package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;

/**
 * One of the forest boss's floating earth platforms (#699, D174): a one-way platform the boss lifts {@value #RISE_PX} px for a
 * while and lets down again. It rises and sinks at a steady speed over {@value #MOVE_SECONDS} s and carries a hero standing on
 * it, as every escalator does. It never moves on its own: the boss drives it through {@code Level}. It draws the forest
 * tileset's floating earth island (the two tiles the map painted before, ForestTerrain 102 and 103), so it looks the same at
 * rest. World Y grows downward: rising is a smaller Y.
 */
public final class BossLift extends Escalator {
    public static final float RISE_PX = 32, MOVE_SECONDS = .5f;
    private static final float SPEED = RISE_PX / MOVE_SECONDS;
    private static final String TILESET = "images/Tileset/ForestTerrain.png";
    private static final float TILE = 16, ISLAND_LEFT_X = 16, ISLAND_RIGHT_X = 32, ISLAND_Y = 80;

    private final float restY;
    private final TextureRegion left, right;
    private boolean raised;

    public BossLift(Assets assets, float x, float y, float w, float h) {
        super(x, y, w, h);
        restY = y;
        left = assets.region(TILESET, ISLAND_LEFT_X, ISLAND_Y, TILE, TILE);
        right = assets.region(TILESET, ISLAND_RIGHT_X, ISLAND_Y, TILE, TILE);
    }

    /** Starts the rise; false, nothing changed, unless it lies at rest. */
    public boolean raise() {
        if (raised || position.y != restY) return false;
        raised = true;
        return true;
    }

    /** Starts the descent; false, nothing changed, unless it is up or rising. */
    public boolean lower() {
        if (!raised) return false;
        raised = false;
        return true;
    }

    /** Back at rest at once (a new attempt). */
    public void settle() {
        raised = false;
        position.y = restY;
    }

    public float restY() { return restY; }
    /** True while it is up, rising or holding: from {@link #raise} to {@link #lower}. */
    public boolean isRaised() { return raised; }
    /** True when it stands at its full height. */
    public boolean isFullyRaised() { return raised && position.y == restY - RISE_PX; }
    /** True when it lies at rest, not moving. */
    public boolean isAtRest() { return !raised && position.y == restY; }

    @Override public boolean isRunning() { return position.y != (raised ? restY - RISE_PX : restY); }

    @Override
    public void update(float dt) {
        float target = raised ? restY - RISE_PX : restY;
        float step = SPEED * dt;
        if (Math.abs(target - position.y) <= step) position.y = target;
        else position.y += Math.signum(target - position.y) * step;
    }

    @Override
    public void restore(Snapshot snapshot) {
        super.restore(snapshot);
        raised = position.y < restY;
    }

    @Override
    public void render(Batch batch) {
        batch.draw(left, position.x, position.y, TILE, TILE);
        batch.draw(right, position.x + TILE, position.y, TILE, TILE);
    }
}
