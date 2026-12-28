package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.SpriteSheets;

/**
 * The one shadow that shows where a thing will land (D245, D323): under a falling stone, a boss's rock, the magpie's cone and the dripping
 * stalactite's drop. It is dark and lies ON the floor: its top edge is the floor line and it covers the pale lip of grass or stone below
 * (world Y grows downward), which shows through it. Over the line it was dark on the dark forest, under the runner's own feet. It grows by
 * its three frames, 12, 18 and 24 px wide, never by scaling. Measured by {@code tools/check_contrast.py} (check_ground_shadows).
 */
public final class GroundShadow {
    public static final int FRAMES = 3;
    /** The full-grown shadow's frame. */
    public static final float WIDTH = SpriteSheets.TRAP_SHADOW.width(), HEIGHT = SpriteSheets.TRAP_SHADOW.height();
    /** How much of the floor's lip it covers: the grass still shows through, so it reads as a shadow and not as a hole. */
    public static final float ALPHA = .75f;

    private GroundShadow() { }

    /** The frame {@code progress} (0 to 1) through the growth: 0 small, 1 medium, 2 large, by thirds. */
    public static int frame(float progress) { return Math.min(FRAMES - 1, (int) (progress * FRAMES)); }

    /** Draws it centred on {@code centreX} on the floor whose line is {@code floorY}, cut to the stretch of that floor between {@code from} and {@code to}. */
    public static void draw(Batch batch, TextureRegion[] frames, float progress, float centreX, float floorY, float from, float to) {
        float saved = batch.getPackedColor();
        batch.setColor(1, 1, 1, ALPHA);
        AimedThrow.floorStrip(batch, frames[frame(progress)], centreX - WIDTH / 2f, WIDTH, floorY, HEIGHT, from, to);
        batch.setPackedColor(saved);
    }
}
