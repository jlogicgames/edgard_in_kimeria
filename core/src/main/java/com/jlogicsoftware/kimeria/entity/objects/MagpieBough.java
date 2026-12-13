package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.entity.Entity;

/**
 * The bough a magpie sits on (#949, D221, D122): scenery the {@code Level} adds beside each {@code Magpie}, so that it stays when the
 * bird is killed or its body crumbles. Not solid and never read by gameplay. Its root lies over the bark of a {@code Decor} trunk
 * on the side the magpie's {@code trunk} property names; {@code tools/check_tiled_links.py} ({@code check_branch_roots}) checks it.
 * In a cave (D209: no tree grows there) the magpie carries {@code perch=rock} and the same entity draws a stone shelf instead
 * ({@link SpriteSheets#TRAP_MAGPIE_ROCK}), its root over a far column of the cave's rock; the side is still {@code trunk}.
 * World Y grows downward: the bough's top row lies {@link #RISE} px above the bird's feet line, so the feet stand on it.
 */
public final class MagpieBough extends Entity {
    public static final float WIDTH = 48, HEIGHT = 10;
    /** The bough's top row lies this far above the bird's feet line (the frame's bottom). */
    public static final float RISE = 1;
    /** The bird's frame starts this far from the bough's root: the bough's free end reaches past the bird. */
    public static final float ROOT_TO_BIRD = 16;
    /** From the bough's top, the row of its root's collar on the trunk (magpie-bough.grid, rows 1 to 6). */
    public static final float JOINT_ROW = 3;

    private final TextureRegion region;

    /** @param birdX the bird frame's left edge; @param birdFeetY the bird frame's bottom, its floor line. */
    public MagpieBough(Assets assets, float birdX, float birdFeetY, float birdWidth, boolean trunkLeft) { this(assets, birdX, birdFeetY, birdWidth, trunkLeft, false); }

    /** @param rock a stone shelf of a cave instead of a bark bough: the same size, joint and place. */
    public MagpieBough(Assets assets, float birdX, float birdFeetY, float birdWidth, boolean trunkLeft, boolean rock) {
        super(trunkLeft ? birdX - ROOT_TO_BIRD : birdX + birdWidth + ROOT_TO_BIRD - WIDTH, birdFeetY - RISE, WIDTH, HEIGHT);
        facingRight = trunkLeft;
        region = (rock ? SpriteSheets.TRAP_MAGPIE_ROCK : SpriteSheets.TRAP_MAGPIE_BOUGH).frame(assets);
    }

    @Override public void update(float dt) { }

    @Override
    public void render(Batch batch) {
        if (facingRight) batch.draw(region, position.x, position.y, WIDTH, HEIGHT);
        else batch.draw(region, position.x + WIDTH, position.y, -WIDTH, HEIGHT);
    }
}
