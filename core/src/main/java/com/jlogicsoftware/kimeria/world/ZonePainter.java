package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.jlogicsoftware.kimeria.entity.LethalZones;

/** The lethal places in the F1 view (#1290), as outlines: magenta where something kills now, yellow where it will. */
final class ZonePainter implements LethalZones.Zones {
    private static final Color LIVE = new Color(1f, .2f, 1f, 1f), COMING = new Color(1f, .9f, .2f, 1f);
    private static final int OVAL_SIDES = 32, SIDES = 2;
    private static final float TURN = 360f;
    ShapeRenderer sr;

    private void colour(boolean live) {
        sr.setColor(live ? LIVE : COMING);
    }

    @Override public void box(boolean live, float x, float y, float width, float height) {
        colour(live);
        sr.rect(x, y, width, height);
    }

    @Override public void oval(boolean live, float centreX, float centreY, float halfWidth, float halfHeight, float left, float right, float bottom) {
        colour(live);
        float fromX = MathUtils.clamp(centreX + halfWidth, left, right), fromY = Math.min(centreY, bottom);
        for (int i = 1; i <= OVAL_SIDES; i++) {
            float angle = TURN * i / OVAL_SIDES;
            float x = MathUtils.clamp(centreX + halfWidth * MathUtils.cosDeg(angle), left, right), y = Math.min(centreY + halfHeight * MathUtils.sinDeg(angle), bottom);
            sr.line(fromX, fromY, x, y);
            fromX = x;
            fromY = y;
        }
    }

    @Override public void bar(boolean live, float x0, float y0, float x1, float y1, float half) {
        box(live, x0 - half, y0 - half, half + half, half + half);
        box(live, x1 - half, y1 - half, half + half, half + half);
        for (int side = -1; side <= 1; side += SIDES) {
            sr.line(x0 + side * half, y0 - half, x1 + side * half, y1 - half);
            sr.line(x0 + side * half, y0 + half, x1 + side * half, y1 + half);
        }
    }
}
