package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * The shield on the web loading screen: one static, fully lit pixel-art frame (crown, shield and sun), {@code assets/images/ui/loading-shield.png},
 * {@link #WIDTH} by {@link #HEIGHT} art pixels. It is drawn Nearest at a whole-number scale so the pixels stay crisp; the progress is
 * the bar under it ({@link LoadingScene}), not this picture. The region is flipped once for the Y-down projection the loading screen sets:
 * {@link #draw} takes the picture's top-left corner and covers it downward. Drawing allocates nothing and leaves the batch colour alone.
 */
public final class LoadingShield {
    public static final String ART = "images/ui/loading-shield.png";
    /** The picture in art pixels, cropped to its outline: no blank row or column, the crown's centre ball on row 0, the shield's tip on the last row. */
    public static final int WIDTH = 58, HEIGHT = 92;
    /** The outer ink columns of the shield's gold border, its widest part: the progress bar's outer ink lines up with them (D212). */
    public static final int OUTLINE_LEFT = 0, OUTLINE_RIGHT = WIDTH - 1;

    private final TextureRegion region;

    /** The shield over a region already cut and flipped for the Y-down projection. */
    public LoadingShield(TextureRegion region) {
        this.region = region;
    }

    /** The shield over the picture's texture, which gets Nearest filtering. */
    public static LoadingShield of(Texture texture) {
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        TextureRegion region = new TextureRegion(texture, 0, 0, WIDTH, HEIGHT);
        region.flip(false, true);
        return new LoadingShield(region);
    }

    /** Draws the shield with its top-left at ({@code x}, {@code y}), {@code scale} screen pixels to an art pixel (a whole number keeps it crisp). */
    public void draw(Batch batch, float x, float y, float scale) {
        batch.draw(region, x, y, WIDTH * scale, HEIGHT * scale);
    }
}
