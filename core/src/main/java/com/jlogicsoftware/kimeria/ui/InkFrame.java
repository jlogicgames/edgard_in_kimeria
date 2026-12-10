package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;

/**
 * A box ruled in ink on a page of the book (#903, D217): the authored nine-patch {@code assets/images/ui/book-ink-frame.png}
 * (art/ui/book/ink-frame.grid), its corners as drawn and its plain sides stretched. The nine pieces are cut once; drawing
 * allocates nothing.
 */
final class InkFrame {
    static final String ART = "images/ui/book-ink-frame.png";
    /** The picture is three parts of this size across and down: a corner, a side, a corner. */
    static final int PART = 8;
    private static final int PARTS = 3;

    private final TextureRegion[] pieces = new TextureRegion[PARTS * PARTS];

    InkFrame(Assets assets) {
        for (int row = 0; row < PARTS; row++)
            for (int column = 0; column < PARTS; column++)
                pieces[row * PARTS + column] = assets.region(ART, column * PART, row * PART, PART, PART);
    }

    /** The frame over the rectangle whose top left is ({@code x}, {@code y}), {@code width} by {@code height} (Y down). */
    void draw(Batch batch, float x, float y, float width, float height) {
        for (int row = 0; row < PARTS; row++) {
            float top = row == 0 ? y : row == 1 ? y + PART : y + height - PART;
            float h = row == 1 ? height - 2 * PART : PART;
            for (int column = 0; column < PARTS; column++) {
                float left = column == 0 ? x : column == 1 ? x + PART : x + width - PART;
                float w = column == 1 ? width - 2 * PART : PART;
                batch.draw(pieces[row * PARTS + column], left, top, w, h);
            }
        }
    }
}
