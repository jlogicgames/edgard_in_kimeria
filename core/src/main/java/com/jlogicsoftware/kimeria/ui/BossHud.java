package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Matrix4;
import com.jlogicsoftware.kimeria.ArtifactInventory;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.entity.enemy.Boss;
import com.jlogicsoftware.kimeria.localization.Msg;

/** Replaceable PNG art; all sprite sizes and layout measurements live together below. */
public final class BossHud {
    private static final String ART = "images/ui/boss/";
    public static final int FRAME_WIDTH = 224;
    private static final int FRAME_HEIGHT = 26;
    private static final int SEGMENT_WIDTH = 14, SEGMENT_HEIGHT = 16, SEGMENT_GAP = 3;
    private static final int INSET_X = 12, INSET_Y = 5;
    private static final float TOP = 50, LABEL_TOP = 32, ELIXIR_SIZE = 16;
    /** The bottom edge of the boss bar's frame, for the layout tests. */
    public static final float BOTTOM = TOP + FRAME_HEIGHT;
    /** Left edge of the elixir icon, from the frame's left edge; it sits on the label's row, so the centred label must end before it. */
    public static final int ELIXIR_OFFSET = FRAME_WIDTH - 48;
    /** How far the elixir icon sits above the label row (Y-down: subtracted from LABEL_TOP, so it is drawn higher). */
    private static final float ELIXIR_RISE = 2;
    /** The empowered label, one string built once from the multiplier so it never drifts from the damage (D317: x3). */
    private static final String EMPOWERED_LABEL = "x" + (int) ArtifactInventory.BOSS_ELIXIR_MULTIPLIER;
    /** Where the label ends: the right edge the old "x10" had (it began 28 px in and was 20 px wide, 7 px per glyph step), so a one-digit label stays flush right. */
    private static final float EMPOWERED_LABEL_RIGHT = FRAME_WIDTH - 8;
    private final TextureRegion frame, filled, empty, elixir;
    private final Assets assets;
    private final BitmapFont font;
    private final GameContext game;
    private final Matrix4 textProjection;
    /** The batch's projection while the label uses {@link #textProjection}; a field so no frame copies a matrix. */
    private final Matrix4 previousProjection = new Matrix4();
    private final float logicalWidth, logicalHeight;
    /** The label is centred over the frame; its width is measured again only when the text changes (a language switch), never per frame. */
    private final GlyphLayout labelLayout = new GlyphLayout();
    private String labelText;
    private float labelWidth;
    /** The empowered label's width, measured once in the constructor so it can be right aligned without a per-frame layout. */
    private final float empoweredWidth;

    public BossHud(Assets assets, GameContext game, Matrix4 textProjection, float width, float height) {
        this.assets = assets;
        this.game = game;
        this.textProjection = textProjection;
        logicalWidth = width;
        logicalHeight = height;
        frame = assets.region(ART + "frame.png", 0, 0, FRAME_WIDTH, FRAME_HEIGHT);
        filled = assets.region(ART + "segment-filled.png", 0, 0, SEGMENT_WIDTH, SEGMENT_HEIGHT);
        empty = assets.region(ART + "segment-empty.png", 0, 0, SEGMENT_WIDTH, SEGMENT_HEIGHT);
        elixir = assets.region(ART + "elixir.png", 0, 0, (int) ELIXIR_SIZE, (int) ELIXIR_SIZE);
        font = assets.font(FontSizes.LABEL);
        labelLayout.setText(font, EMPOWERED_LABEL);
        empoweredWidth = labelLayout.width;
    }

    private static void glow(Batch batch, TextureRegion art, float x, float y, float width, float height) {
        int src = batch.getBlendSrcFunc(), dst = batch.getBlendDstFunc();
        int srcAlpha = batch.getBlendSrcFuncAlpha(), dstAlpha = batch.getBlendDstFuncAlpha();
        batch.setBlendFunctionSeparate(GL20.GL_SRC_ALPHA, GL20.GL_ONE, srcAlpha, dstAlpha);
        batch.draw(art, x, y, width, height);
        batch.setBlendFunctionSeparate(src, dst, srcAlpha, dstAlpha);
    }

    public void render(Batch batch, Boss boss, boolean empowered) {
        if (boss == null) return;
        Color tint = batch.getColor();
        float beforeR = tint.r, beforeG = tint.g, beforeB = tint.b, beforeA = tint.a;
        float x = (logicalWidth - FRAME_WIDTH) / 2f;
        var feedback = boss.feedback();
        float energy = feedback.displayedEnergy(boss.energy());
        batch.setColor(Color.WHITE);
        batch.draw(frame, x, TOP, FRAME_WIDTH, FRAME_HEIGHT);
        for (int i = 0; i < Boss.MAX_ENERGY; i++) {
            float sx = x + INSET_X + i * (SEGMENT_WIDTH + SEGMENT_GAP);
            float sy = TOP + INSET_Y;
            batch.draw(empty, sx, sy, SEGMENT_WIDTH, SEGMENT_HEIGHT);
            // Alpha filling keeps replacement sprites intact rather than slicing their bevels.
            float fill = Math.max(0, Math.min(1, energy - i));
            if (fill > 0) {
                batch.setColor(1, 1, 1, fill);
                batch.draw(filled, sx, sy, SEGMENT_WIDTH, SEGMENT_HEIGHT);
            }
            float lost = feedback.lostSegmentAlpha(i);
            if (lost > 0) {
                batch.setColor(1f, .8f, .35f, lost);
                glow(batch, filled, sx, sy, SEGMENT_WIDTH, SEGMENT_HEIGHT);
            }
            batch.setColor(Color.WHITE);
        }
        if (feedback.restoreAlpha() > 0) {
            batch.setColor(1, 1, .65f, feedback.restoreAlpha() * .65f);
            glow(batch, frame, x, TOP, FRAME_WIDTH, FRAME_HEIGHT);
            batch.setColor(Color.WHITE);
        }
        if (empowered) batch.draw(elixir, x + ELIXIR_OFFSET, LABEL_TOP - ELIXIR_RISE, ELIXIR_SIZE, ELIXIR_SIZE);

        previousProjection.set(batch.getProjectionMatrix());
        Color fontTint = font.getColor();
        float fontR = fontTint.r, fontG = fontTint.g, fontB = fontTint.b, fontA = fontTint.a;
        batch.setProjectionMatrix(textProjection);
        font.setColor(Color.WHITE);
        String label = Msg.BOSS.t(game.language());
        if (!label.equals(labelText)) {
            labelText = label;
            labelLayout.setText(font, label);
            labelWidth = labelLayout.width;
        }
        font.draw(batch, label, Math.round(x + (FRAME_WIDTH - labelWidth) / 2f), logicalHeight - LABEL_TOP);
        if (empowered) font.draw(batch, EMPOWERED_LABEL, x + EMPOWERED_LABEL_RIGHT - empoweredWidth, logicalHeight - LABEL_TOP);
        font.setColor(fontR, fontG, fontB, fontA);
        batch.setProjectionMatrix(previousProjection);
        batch.setColor(beforeR, beforeG, beforeB, beforeA);
    }
}
