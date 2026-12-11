package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.entity.Entity;

/**
 * The bough an owl sits on (#955, D250, D122): scenery the {@code Level} adds beside each {@code Owl}, so that it stays when the bird is
 * killed or its body crumbles. Not solid and never read by gameplay. Its root lies over the bark of a {@code Decor} trunk on the side the
 * owl's {@code trunk} property names; {@code tools/check_tiled_links.py} ({@code check_branch_roots}) checks it. World Y grows downward:
 * the bough's top row lies {@link #RISE} px above the bird's feet line, so the talons stand on it.
 */
public final class OwlBough extends Entity {
    public static final float WIDTH = 48, HEIGHT = 10;
    /** The bough's top row lies this far above the bird's feet line (the frame's bottom). */
    public static final float RISE = 1;
    /** The bird's frame starts this far from the bough's root: the bough's free end reaches past the bird. */
    public static final float ROOT_TO_BIRD = 16;
    /** From the bough's top, the row of its root's collar on the trunk (owl-bough.grid, rows 1 to 6). */
    public static final float JOINT_ROW = 3;

    private final TextureRegion region;

    /** @param birdX the bird frame's left edge; @param birdFeetY the bird frame's bottom, its floor line. */
    public OwlBough(Assets assets, float birdX, float birdFeetY, float birdWidth, boolean trunkLeft) {
        super(trunkLeft ? birdX - ROOT_TO_BIRD : birdX + birdWidth + ROOT_TO_BIRD - WIDTH, birdFeetY - RISE, WIDTH, HEIGHT);
        facingRight = trunkLeft;
        region = SpriteSheets.TRAP_OWL_BOUGH.frame(assets);
    }

    @Override public void update(float dt) { }

    @Override
    public void render(Batch batch) {
        if (facingRight) batch.draw(region, position.x, position.y, WIDTH, HEIGHT);
        else batch.draw(region, position.x + WIDTH, position.y, -WIDTH, HEIGHT);
    }
}
