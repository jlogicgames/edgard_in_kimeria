package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.entity.Entity;

/**
 * What is seen of the Swamp's black water or of a pool of mire, drawn over the hero, so whatever sinks goes out of sight. It holds nobody. Black water drowns the hero
 * ({@code world.BlackWater}); the mire does nothing itself: that is the {@code QuickSand} block it lies on.
 */
public final class BogSurface extends Entity {
    private static final int TILE = 16, SURFACES = 2, DEEP = 2;
    private static final float FRAME_SECONDS = .6f;
    private final TextureRegion[] frames = new TextureRegion[SURFACES + 1];
    private final boolean mire;
    private float clock;

    /** Whole tiles only: the box is laid in cells of 16 px. */
    public BogSurface(Assets assets, float x, float y, float w, float h, boolean mire) {
        super(x, y, w, h);
        if (!(w > 0) || !(h > 0) || w % TILE != 0 || h % TILE != 0) throw new IllegalArgumentException("a bog's surface is laid in tiles of " + TILE + " px");
        this.mire = mire;
        SpriteSheets.Sheet sheet = mire ? SpriteSheets.BOG_MIRE : SpriteSheets.BOG_WATER;
        for (int i = 0; i < frames.length; i++) frames[i] = sheet.frame(assets, i, 0);
    }

    /** The water of a beaver's lodge comes up to {@code y} ({@link RisingWater}): a smaller y, and its foot stays where it is. */
    void riseTo(float y) {
        size.y += position.y - y;
        position.y = y;
    }

    /** Black water: whoever sinks into it is lost at once. */
    public boolean drowns() { return !mire; }

    @Override public void update(float dt) { clock = (clock + dt) % (SURFACES * FRAME_SECONDS); }

    @Override public void render(Batch batch) {
        TextureRegion surface = frames[(int) (clock / FRAME_SECONDS) % SURFACES];
        float y = MathUtils.ceil(position.y); // on whole pixels while it rises
        for (float top = 0; top < size.y; top += TILE)
            for (float left = 0; left < size.x; left += TILE) batch.draw(top == 0 ? surface : frames[DEEP], position.x + left, y + top, TILE, TILE);
    }
}
