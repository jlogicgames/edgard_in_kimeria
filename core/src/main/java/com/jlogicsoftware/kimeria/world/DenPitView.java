package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;

/**
 * The look of a den's pit (#995, D71): one 48 x 64 picture, always drawn, from the floor's top down to the room's lower edge, so the pit reads as "something is down
 * there" before it is jumped. The file look-up is done once per instance and the regions again only when a placement needs other rows, by the first frame that draws it (the constructor touches no GL, so a headless level still builds); a picture that is not there yet draws nothing (the pit still works). Draw only: the fall is {@link Level}'s.
 */
final class DenPitView {
    static final String PATH = "images/objects/den-pit.png";
    private static final float PROBE = 8, SOURCE_HEIGHT = 64;
    /** Half the picture's width: the left half is columns 0 to 23, the right half 24 to 47. */
    private static final int HALF = 24;
    private final Assets assets;
    private TextureRegion left, right;
    private boolean looked, exists;
    /** The rows cut off the top of each half the regions were made for (-1: none yet): a placement that asks the same again reuses them. */
    private int madeLeft = -1, madeRight = -1;
    private float x, y, width, height, leftTop, rightTop;
    private boolean placed;

    DenPitView(Assets assets) { this.assets = assets; }

    /**
     * Puts the picture over the pit {@code pit} of the room just built. The floors on its two sides may lie lower than the rectangle's top (forest-midges: 320 and 336 under a
     * rectangle at 304), and the roots must not hang in the air over a lip, so each half of the picture starts at the floor top on its own side, never higher than the rectangle.
     */
    void place(Rectangle pit, RoomGround ground) {
        x = pit.x; y = pit.y; width = pit.width; height = pit.height; placed = true;
        leftTop = floorTop(ground, pit.x - PROBE);
        rightTop = floorTop(ground, pit.x + pit.width + PROBE);
    }

    private float floorTop(RoomGround ground, float probeX) {
        float top = ground.surfaceUnder(probeX, y - 1, y + height);
        return Float.isNaN(top) ? y : Math.max(y, Math.min(top, y + height));
    }

    void clear() { placed = false; }

    boolean placed() { return placed; }

    /** Where the left half's picture starts (world y, larger is lower): its floor's top, for tests. */
    float leftTop() { return leftTop; }

    /** Where the right half's picture starts, for tests. */
    float rightTop() { return rightTop; }

    void render(Batch batch) {
        if (!placed) return;
        if (!looked) { looked = true; exists = Gdx.files.internal(PATH).exists(); }
        if (exists) cut();
        draw(batch, left, x, leftTop);
        draw(batch, right, x + width / 2, rightTop);
    }

    /** The two halves of the picture, each without the rows above its floor: made by the first frame that draws them, and again only when a placement cuts other rows. */
    private void cut() {
        float scale = SOURCE_HEIGHT / height;
        int cutLeft = Math.round((leftTop - y) * scale), cutRight = Math.round((rightTop - y) * scale);
        if (cutLeft == madeLeft && cutRight == madeRight) return;
        madeLeft = cutLeft; madeRight = cutRight; left = right = null;
        if (cutLeft < SOURCE_HEIGHT) left = assets.region(PATH, 0, cutLeft, HALF, (int) SOURCE_HEIGHT - cutLeft);
        if (cutRight < SOURCE_HEIGHT) right = assets.region(PATH, HALF, cutRight, HALF, (int) SOURCE_HEIGHT - cutRight);
    }

    private void draw(Batch batch, TextureRegion half, float hx, float top) {
        if (half != null) batch.draw(half, hx, top, width / 2, y + height - top);
    }
}
