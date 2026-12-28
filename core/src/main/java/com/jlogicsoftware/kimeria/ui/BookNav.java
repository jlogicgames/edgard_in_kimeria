package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.Assets;

/**
 * The one way about the book (#1212, D320): a pair of arrows under it, back at the left and next at the right, and the exit sign
 * at its top right. Every screen of the book draws these and reads the same places. An arrow is drawn only when a press on it
 * acts. The exit sign's button is {@link TouchControls#renderExitButton}; on a keyboard or a pad its key is named beside it.
 */
public final class BookNav {
    public static final String ARROW_ART = "images/HUD/touch/book-arrow.png";
    public static final int ARROW_WIDTH = 14, ARROW_HEIGHT = 16;
    /** The arrows' left edges and their top, on the black under the cover, clear of the bookmark at the left. */
    public static final float BACK_X = 83f, NEXT_X = 587f, ARROW_TOP = 335f;
    /** A tap on the lower left of the screen answers "back" (#797); everywhere else it goes on. */
    public static final float BACK_ZONE_W = 640f / 3f, BACK_ZONE_TOP = 204f, SCREEN_BOTTOM = 360f;
    /** The key's name beside the exit sign: its right edge and the top of its capitals. */
    public static final float KEY_RIGHT = 588f, KEY_TOP = 23f;

    private BookNav() { }

    /** The arrow art, pointing right. */
    public static TextureRegion arrow(Assets assets) {
        return assets.region(ARROW_ART, 0, 0, ARROW_WIDTH, ARROW_HEIGHT);
    }

    /** Draws the arrows that act now (Y-down screen projection); {@code arrow} may be null when nothing is drawn. Allocation free. */
    public static void arrows(Batch batch, TextureRegion arrow, boolean back, boolean next) {
        if (arrow == null) return;
        if (back) batch.draw(arrow, BACK_X + ARROW_WIDTH, ARROW_TOP, -ARROW_WIDTH, ARROW_HEIGHT);
        if (next) batch.draw(arrow, NEXT_X, ARROW_TOP, ARROW_WIDTH, ARROW_HEIGHT);
    }

    /** True for a point of the back zone. */
    public static boolean inBackZone(float x, float y) {
        return x >= 0f && x < BACK_ZONE_W && y >= BACK_ZONE_TOP && y < SCREEN_BOTTOM;
    }

    /** True for a click on the exit sign. */
    public static boolean onExit(Vector2 p) {
        float dx = p.x - TouchControls.SKIP_X, dy = p.y - TouchControls.SKIP_Y;
        return dx * dx + dy * dy <= TouchControls.SKIP_RADIUS * TouchControls.SKIP_RADIUS;
    }
}
