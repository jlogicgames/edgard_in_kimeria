package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.entity.Entity;

/**
 * A piece of the healer's broken tablet (#994, D308): the guardian's reward, which appears on the boss room's floor where the
 * guardian stood, fades in over {@value #APPEAR_SECONDS} s, and is taken by the hero in the victory scene. It exists only in that
 * scene: it is no collectible (no HUD slot, no pickup flight, D132), is never saved and never rolled back. World Y grows downward:
 * {@code position.y} is its top edge, {@code position.y + SIZE} the floor it lies on.
 */
public final class TabletPiece extends Entity {
    public static final float SIZE = 16f, APPEAR_SECONDS = .6f;
    private static final String SPRITE = "images/objects/tablet-piece.png";

    private final TextureRegion region;
    private float shown;

    /** @param x the piece's centre x; {@code floorY} the floor it lies on */
    public TabletPiece(Assets assets, float x, float floorY) {
        super(x - SIZE / 2f, floorY - SIZE, SIZE, SIZE);
        region = assets.region(SPRITE, 0, 0, SIZE, SIZE);
    }

    @Override
    public void update(float dt) {
        shown = Math.min(APPEAR_SECONDS, shown + dt);
    }

    /** True once it has faded in: the hero walks to it from then on. */
    public boolean ready() { return shown >= APPEAR_SECONDS; }

    @Override
    public void render(Batch batch) {
        batch.setColor(1f, 1f, 1f, shown / APPEAR_SECONDS);
        batch.draw(region, position.x, position.y, SIZE, SIZE);
        batch.setColor(1f, 1f, 1f, 1f);
    }
}
