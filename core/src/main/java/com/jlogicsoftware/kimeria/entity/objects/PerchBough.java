package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.entity.Entity;

/**
 * What a bird's bough is, whichever bird (D122): a 48x10 piece of scenery whose top row lies {@link #RISE} px above the bird's feet line,
 * rooted on the side of its trunk, drawn mirrored when the trunk is on the right. {@link OwlBough} and {@link MagpieBough} give it a picture.
 */
abstract class PerchBough extends Entity {
    public static final float WIDTH = 48, HEIGHT = 10;
    /** The bough's top row lies this far above the bird's feet line (the frame's bottom). */
    public static final float RISE = 1;
    /** The bird's frame starts this far from the bough's root: the bough's free end reaches past the bird. */
    public static final float ROOT_TO_BIRD = 16;
    /** From the bough's top, the row of its root's collar on the trunk (rows 1 to 6 of the bough's grid). */
    public static final float JOINT_ROW = 3;

    private final TextureRegion region;

    /** @param birdX the bird frame's left edge; @param birdFeetY the bird frame's bottom, its floor line. */
    PerchBough(TextureRegion region, float birdX, float birdFeetY, float birdWidth, boolean trunkLeft) {
        super(trunkLeft ? birdX - ROOT_TO_BIRD : birdX + birdWidth + ROOT_TO_BIRD - WIDTH, birdFeetY - RISE, WIDTH, HEIGHT);
        facingRight = trunkLeft;
        this.region = region;
    }

    @Override public void update(float dt) { }

    @Override
    public void render(Batch batch) {
        if (facingRight) batch.draw(region, position.x, position.y, WIDTH, HEIGHT);
        else batch.draw(region, position.x + WIDTH, position.y, -WIDTH, HEIGHT);
    }
}
