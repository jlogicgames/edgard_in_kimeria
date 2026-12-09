package com.jlogicsoftware.kimeria.effects;

import com.badlogic.gdx.graphics.glutils.ShaderProgram;

/**
 * The optional video modes of #905: a colour palette ({@link VideoPalette}), a CRT monitor look, and how much of them the text and HUD
 * take ({@link VideoText}). All are off by default. This holds what is on the screen now; {@code Settings} holds the player's choice,
 * which the debug keys do not write. Nothing here allocates per frame (the palettes are built once and uploaded as they are).
 */
public final class VideoFilter {
    private static final int RGB = 3, GREEN = 1, BLUE = 2;
    private static final int BYTE_MASK = 0xFF, RED_SHIFT = 16, GREEN_SHIFT = 8;
    private static final float BYTE_MAX = 255f, SCAN_DEPTH = 0.25f, MASK_STRENGTH = 0.25f;
    public static final int CGA_PALETTE_1 = 0, CGA_PALETTE_0 = 1, CGA_MODE_5 = 2, CGA_16 = 3;
    private static final int[][] PALETTE_HEX = {
        {0x000000, 0x55FFFF, 0xFF55FF, 0xFFFFFF},
        {0x000000, 0x55FF55, 0xFF5555, 0xFFFF55},
        {0x000000, 0x55FFFF, 0xFF5555, 0xFFFFFF},
        {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xAA5500, 0xAAAAAA,
         0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF},
    };
    private static final float[][] PALETTES = new float[PALETTE_HEX.length][];
    static {
        for (int p = 0; p < PALETTE_HEX.length; p++) {
            float[] rgb = new float[PALETTE_HEX[p].length * RGB];
            for (int i = 0; i < PALETTE_HEX[p].length; i++) {
                int hex = PALETTE_HEX[p][i];
                rgb[i * RGB] = ((hex >> RED_SHIFT) & BYTE_MASK) / BYTE_MAX;
                rgb[i * RGB + GREEN] = ((hex >> GREEN_SHIFT) & BYTE_MASK) / BYTE_MAX;
                rgb[i * RGB + BLUE] = (hex & BYTE_MASK) / BYTE_MAX;
            }
            PALETTES[p] = rgb;
        }
    }

    private static final float LOGICAL_W = 640f, LOGICAL_H = 360f;
    private static final float LIFT_4 = 0.6f, LIFT_16 = 0.8f, DITHER_4 = 0.5f, DITHER_16 = 0.15f, BLEED_PX = 0.5f, VIGNETTE = 0.35f;
    private static final float MASK_MIN_SCALE = 3f; // a triad needs three screen pixels per logical pixel

    private static VideoPalette palette = VideoPalette.OFF;
    private static boolean crt;
    private static VideoText text = VideoText.OFF;

    private VideoFilter() {
    }

    /** True while a palette or the CRT look is on: only then does a frame take the extra passes. */
    public static boolean active() { return palette != VideoPalette.OFF || crt; }

    /** True while the text and HUD pass needs {@code ui_filter.frag}: otherwise it draws as without any video mode. */
    public static boolean filtersText() { return active() && text != VideoText.OFF; }

    public static VideoPalette palette() { return palette; }

    public static boolean crt() { return crt; }

    public static VideoText text() { return text; }

    public static void set(VideoPalette colours, boolean crtOn, VideoText textTreatment) {
        palette = colours;
        crt = crtOn;
        text = textTreatment;
    }

    private static float lift() { return palette == VideoPalette.COLOURS_16 ? LIFT_16 : LIFT_4; }

    private static float dither() { return palette == VideoPalette.COLOURS_16 ? DITHER_16 : DITHER_4; }

    /** The palette's colours, or nothing to upload while it is off ({@code uCga} 0 keeps the shader from reading them). */
    private static void colours(ShaderProgram shader, boolean modes) {
        boolean on = modes && palette != VideoPalette.OFF;
        shader.setUniformf("uCga", on ? 1f : 0f);
        if (!on) return;
        float[] rgb = PALETTES[palette.index()];
        shader.setUniformi("uPalN", rgb.length / RGB);
        shader.setUniform3fv("uPal", rgb, 0, rgb.length); // the web backend uploads the whole array, so offset 0 and the full length
    }

    /**
     * Every uniform of the scene pass, set on every frame so a mode that was switched off leaves nothing behind. With {@code modes}
     * false the pass adds no video mode (a paused conversation, which took its text treatment while it was drawn).
     */
    public static void applyScene(ShaderProgram shader, int bufferW, int bufferH, boolean modes) {
        shader.setUniformf("uRes", LOGICAL_W, LOGICAL_H);
        shader.setUniformf("uPx", bufferW, bufferH);
        shader.setUniformf("uCrt", modes && crt ? 1f : 0f);
        colours(shader, modes);
        shader.setUniformf("uLift", lift());
        shader.setUniformf("uDither", dither());
        shader.setUniformf("uScan", SCAN_DEPTH);
        shader.setUniformf("uMask", bufferW / LOGICAL_W >= MASK_MIN_SCALE ? MASK_STRENGTH : 0f);
        shader.setUniformf("uBleed", BLEED_PX);
        shader.setUniformf("uVig", VIGNETTE);
    }

    /** The UI pass: {@code originX}, {@code originY} and {@code scale} place the picture in the backbuffer. */
    public static void applyUi(ShaderProgram shader, float originX, float originY, float scale) {
        shader.setUniformf("uRes", LOGICAL_W, LOGICAL_H);
        shader.setUniformf("uViewOrigin", originX, originY);
        shader.setUniformf("uViewScale", scale);
        shader.setUniformf("uCrt", crt ? 1f : 0f);
        colours(shader, true);
        shader.setUniformf("uLift", lift());
        shader.setUniformf("uScan", SCAN_DEPTH);
        shader.setUniformf("uVig", VIGNETTE);
        shader.setUniformi("uTextLevel", text.ordinal());
    }
}
