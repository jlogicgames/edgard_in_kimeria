package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.utils.Align;
import com.jlogicsoftware.kimeria.input.DevKey;

/**
 * The list of the debug keys that {@code ~} shows in a developer run (#1291): {@link DevKey#ALL} in two rows on a dark plate under the
 * HUD's top row, under the boss bar when there is one. The words are laid out again only when F1 or F2 is switched, so a frame allocates nothing.
 */
public final class DevKeyList {
    static final int COLUMNS = 5, ROWS = (DevKey.ALL.length + COLUMNS - 1) / COLUMNS;
    static final float PADDING = 3, COLUMN_WIDTH = 126, WIDTH = COLUMNS * COLUMN_WIDTH + 2 * PADDING;
    public static final float HEIGHT = ROWS * FontSizes.TEXT_LINE + 2 * PADDING, TOP = Hud.TOP_ROW_BOTTOM + PADDING, BOSS_TOP = BossHud.BOTTOM + PADDING;
    private static final float PLATE_ALPHA = 0.8f;
    private final BitmapFontCache[] columns = new BitmapFontCache[COLUMNS];
    private final float left;
    private boolean colliders, invulnerable;

    public DevKeyList(float logicalWidth) { left = (logicalWidth - WIDTH) / 2f; }

    /** Draws the list at once with its plate's top at {@code top}, over all that was drawn before; {@code overlay} must have nothing queued. */
    public void render(Batch batch, Overlay overlay, float top, boolean colliders, boolean invulnerable) {
        if (columns[0] == null || this.colliders != colliders || this.invulnerable != invulnerable) layOut(overlay, colliders, invulnerable);
        float y = Math.round(top);
        overlay.panel(batch, left, y, WIDTH, HEIGHT, PLATE_ALPHA);
        for (int i = 0; i < COLUMNS; i++) {
            columns[i].setPosition(0, -y); // laid out at the top of the screen; the text's y grows upward
            overlay.queueBlock(columns[i], 1f);
        }
        overlay.flushText(batch);
    }

    private void layOut(Overlay overlay, boolean colliders, boolean invulnerable) {
        this.colliders = colliders;
        this.invulnerable = invulnerable;
        for (int i = 0; i < COLUMNS; i++)
            columns[i] = overlay.textBlock(columnText(i, colliders, invulnerable), left + PADDING + i * COLUMN_WIDTH, PADDING, COLUMN_WIDTH, Align.left, Color.WHITE);
    }

    /** The lines of one column, read downward: the key, what it does, and for F1 and F2 whether it is on. */
    static String columnText(int column, boolean colliders, boolean invulnerable) {
        StringBuilder text = new StringBuilder();
        for (int i = column * ROWS; i < Math.min(DevKey.ALL.length, (column + 1) * ROWS); i++) {
            DevKey key = DevKey.ALL[i];
            if (text.length() > 0) text.append('\n');
            text.append(key.key).append(' ').append(key.action);
            if (key == DevKey.COLLIDERS) text.append(colliders ? ": on" : ": off");
            if (key == DevKey.INVULNERABLE) text.append(invulnerable ? ": on" : ": off");
        }
        return text.toString();
    }
}
