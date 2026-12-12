package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.world.LevelFinds;

/**
 * The count of what the run found, shown during the level-end salute (D274, #980, after D189 and D273): up to two rows, centred on the picture,
 * a lore page and a coin (the world sprites, frame 0, at twice their size) each with "found/total" in digits at the 24 px tier (D185), no
 * words and so no catalog entry. The block stands on the lit frame of the healer dialogue's portrait window (the authored
 * {@code images/ui/dialogue-window.png}, D78/D134, no new art), {@link #FRAME_PADDING} px round it, so the digits and icons read against a busy
 * background; the frame fades with the block. A kind with total 0 is not shown, and a level with neither (the tutorial; the boss's level has no salute) draws
 * nothing. The block fades in {@link #FADE_DELAY} s after the salute begins over {@link #FADE_IN} s, holds, and fades out over the last
 * {@link #FADE_OUT} s of {@link Player#SALUTE_SECONDS}: it is never on the screen outside the salute.
 *
 * <p>Drawn in the HUD's fixed 640x360 space; the text goes through the Y-up projection the HUD uses for every {@link BitmapFont} (see
 * {@link Overlay}). Allocation free per frame: the strings and their widths are built when the counts change (once per salute) and the
 * layouts are laid out in place again only while the opacity moves (0.6 s of the 3).
 */
public final class LevelEndFinds {
    /** The salute's first moments stay clear (the hero's pose and the fanfare begin), then the block fades in over {@link #FADE_IN}. */
    public static final float FADE_DELAY = 0.3f, FADE_IN = 0.3f;
    /** The block is gone when the salute ends: it fades out over the last this many seconds. */
    public static final float FADE_OUT = 0.4f;
    /** The page and coin sprites are 16 px frames, drawn at 2x with the Nearest filter: whole pixels, no blur. */
    public static final int FRAME = 16;
    public static final float ICON_SIZE = 2 * FRAME, ICON_TEXT_GAP = 8, ROW_GAP = 4;
    /**
     * The top edge of the first row, from the top of the picture. The card said "about y 100 to 150"; two rows of 32 px icons and a
     * 4 px gap end at {@link #BLOCK_BOTTOM}. Clear of the top HUD row (bottom {@link Hud#TOP_ROW_BOTTOM}), the 52 px the hints own
     * ({@link HintLayout#TOP_MARGIN}) and the room label ({@link Hud#ROOM_LABEL_TOP}).
     */
    public static final float TOP = 100, BLOCK_BOTTOM = TOP + 2 * ICON_SIZE + ROW_GAP;
    /** The portrait window's nine-patch inset (D134): the frame's edge is this far outside the block, its opening is the block's bounds. */
    public static final float FRAME_PADDING = HealerDialogueView.WINDOW_INSET;
    private static final float SHADOW_OFFSET = 1;
    /** The layout's colour table: (glyph index, colour) pairs, the colour an ABGR8888 int whose top byte is the alpha. */
    private static final int COLOR_PAIR = 2, COLOR_VALUE = 1, ALPHA_SHIFT = 24, RGB_MASK = 0x00FFFFFF;
    private static final float ALPHA_MAX = 255f;
    /** The two kinds, in the order the rows are drawn (pages above coins). */
    public static final int PAGES = 0, COINS = 1;
    private static final int ROWS = 2;
    private static final String PAGE_SHEET = "images/objects/page.png", COIN_SHEET = "images/objects/coin.png";

    private final Assets assets;
    private final Matrix4 textProjection;
    private final float logicalWidth, logicalHeight;
    private final HealerDialogueView.Patch frame;
    private final TextureRegion[] icons = new TextureRegion[ROWS];
    private final String[] texts = new String[ROWS];
    private final GlyphLayout[] layouts = new GlyphLayout[ROWS], shadows = new GlyphLayout[ROWS];
    private final boolean[] visible = new boolean[ROWS];
    private final Matrix4 previousProjection = new Matrix4();
    private final Color ink = new Color(Color.WHITE), shadowInk = new Color(Color.BLACK);
    private BitmapFont font;
    private LevelFinds shown;
    /** The opacity the layouts hold now; -1 until a count has been laid out. */
    private float shownAlpha = -1f;
    private int rows;
    private float textWidth, left;

    public LevelEndFinds(Assets assets, Matrix4 textProjection, float logicalWidth, float logicalHeight) {
        this.assets = assets;
        this.textProjection = textProjection;
        this.logicalWidth = logicalWidth;
        this.logicalHeight = logicalHeight;
        // The sheets' own sprites, nothing newly drawn: frame 0 of each 32x16 strip (the coin and the lore page).
        assets.region(PAGE_SHEET, Texture.TextureFilter.Nearest);
        assets.region(COIN_SHEET, Texture.TextureFilter.Nearest);
        icons[PAGES] = assets.region(PAGE_SHEET, 0, 0, FRAME, FRAME);
        icons[COINS] = assets.region(COIN_SHEET, 0, 0, FRAME, FRAME);
        // The lit frame of the dialogue's portrait window, cut once here (nine regions); drawn behind the icons.
        frame = new HealerDialogueView.Patch(assets, HealerDialogueView.UI + "window.png", 0, HealerDialogueView.WINDOW_ART,
            HealerDialogueView.WINDOW_ART, HealerDialogueView.WINDOW_INSET, HealerDialogueView.WINDOW_INSET);
        for (int i = 0; i < ROWS; i++) { layouts[i] = new GlyphLayout(); shadows[i] = new GlyphLayout(); }
    }

    /**
     * The block's opacity {@code elapsed} seconds into a salute of {@code total} seconds: 0 before {@link #FADE_DELAY} and outside the salute, 1 from
     * {@code FADE_DELAY + FADE_IN} to {@code FADE_OUT} before the end, 0 again at the end.
     */
    public static float alpha(float elapsed, float total) {
        if (elapsed <= FADE_DELAY || elapsed >= total) return 0f;
        float in = Math.min(1f, (elapsed - FADE_DELAY) / FADE_IN);
        float out = Math.min(1f, (total - elapsed) / FADE_OUT);
        return Math.min(in, out);
    }

    /** Draws the count when {@code elapsed} (see {@link Player#saluteElapsed}, negative when not saluting) is inside the salute; a no-op otherwise. */
    public void render(Batch batch, float elapsed, LevelFinds finds) {
        if (elapsed < 0f || finds == null || !finds.any()) return;
        float alpha = alpha(elapsed, Player.SALUTE_SECONDS);
        if (alpha <= 0f) return;
        if (finds != shown) prepare(finds);
        if (alpha != shownAlpha) layoutText(alpha);

        float previousColor = batch.getPackedColor();
        batch.setColor(1, 1, 1, alpha);
        frame.draw(batch, frameLeft(), frameTop(), frameWidth(), frameHeight());
        float y = TOP;
        for (int i = 0; i < ROWS; i++) {
            if (!visible[i]) continue;
            batch.draw(icons[i], left, y, ICON_SIZE, ICON_SIZE);
            y += ICON_SIZE + ROW_GAP;
        }
        batch.setPackedColor(previousColor);

        previousProjection.set(batch.getProjectionMatrix()); // a copy: setProjectionMatrix overwrites the batch's own in place
        batch.setProjectionMatrix(textProjection);
        float textX = left + ICON_SIZE + ICON_TEXT_GAP;
        y = TOP;
        for (int i = 0; i < ROWS; i++) {
            if (!visible[i]) continue;
            float baseline = logicalHeight - (y + (ICON_SIZE - layouts[i].height) / 2f);
            font.draw(batch, shadows[i], textX + SHADOW_OFFSET, baseline - SHADOW_OFFSET);
            font.draw(batch, layouts[i], textX, baseline);
            y += ICON_SIZE + ROW_GAP;
        }
        batch.setProjectionMatrix(previousProjection);
    }

    /** The strings, their widest and the block's left edge: once per salute (an event, not a frame). */
    private void prepare(LevelFinds finds) {
        if (font == null) font = assets.font(FontSizes.FINDS);
        shown = finds;
        shownAlpha = -1f;
        visible[PAGES] = finds.showsPages();
        visible[COINS] = finds.showsCoins();
        texts[PAGES] = finds.pagesFound() + "/" + finds.pagesTotal();
        texts[COINS] = finds.coinsFound() + "/" + finds.coinsTotal();
        rows = 0;
        textWidth = 0;
        for (int i = 0; i < ROWS; i++) {
            if (!visible[i]) continue;
            rows++;
            layouts[i].setText(font, texts[i], ink, 0, Align.left, false);
            shadows[i].setText(font, texts[i], shadowInk, 0, Align.left, false);
            textWidth = Math.max(textWidth, layouts[i].width);
        }
        // One column of icons for both rows, the block centred on the picture.
        left = Math.round((logicalWidth - (ICON_SIZE + ICON_TEXT_GAP + textWidth)) / 2f);
    }

    /**
     * The text's opacity: a glyph's colour is fixed when its layout is laid out, so the alpha byte is set in the layouts' colour tables, which the
     * font's cache reads when it draws them (the hints lay the text out again at every opacity). Checked on the cache's own vertices by {@code LevelEndFindsTest}.
     */
    private void layoutText(float alpha) {
        shownAlpha = alpha;
        for (int i = 0; i < ROWS; i++) {
            if (!visible[i]) continue;
            fade(layouts[i], alpha);
            fade(shadows[i], alpha);
        }
    }

    /** The colour table has one pair here (the colour given to {@code setText}); only its alpha byte moves. */
    private static void fade(GlyphLayout layout, float alpha) {
        int opacity = Math.round(alpha * ALPHA_MAX) << ALPHA_SHIFT;
        for (int i = COLOR_VALUE; i < layout.colors.size; i += COLOR_PAIR) layout.colors.set(i, (layout.colors.get(i) & RGB_MASK) | opacity);
    }

    /** The block's bounds for the layout tests: left edge, width, top and bottom from the top of the picture; valid after a count has been shown. */
    public float blockLeft() { return left; }
    public float blockWidth() { return ICON_SIZE + ICON_TEXT_GAP + textWidth; }
    public float blockTop() { return TOP; }
    public float blockBottom() { return TOP + rows * ICON_SIZE + (rows - 1) * ROW_GAP; }
    /** The frame's bounds: the block's, {@link #FRAME_PADDING} px further out on every side (so the content stays where it is). */
    public float frameLeft() { return left - FRAME_PADDING; }
    public float frameWidth() { return blockWidth() + 2 * FRAME_PADDING; }
    public float frameTop() { return blockTop() - FRAME_PADDING; }
    public float frameHeight() { return blockBottom() - blockTop() + 2 * FRAME_PADDING; }
    public int rows() { return rows; }
    public String rowText(int kind) { return visible[kind] ? texts[kind] : ""; }
}
