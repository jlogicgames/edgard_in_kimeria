package com.jlogicsoftware.kimeria.effects;

import com.jlogicsoftware.kimeria.localization.Msg;

/** The colour set of the video modes (#905), in the order the Options row and the debug key cycle through. */
public enum VideoPalette {
    OFF(-1, Msg.OFF),
    /** Cyan, magenta, white. */
    CGA_1(VideoFilter.CGA_PALETTE_1, Msg.PALETTE_CGA_1),
    /** Green, red, yellow. */
    CGA_2(VideoFilter.CGA_PALETTE_0, Msg.PALETTE_CGA_2),
    /** Cyan, red, white. */
    CGA_3(VideoFilter.CGA_MODE_5, Msg.PALETTE_CGA_3),
    COLOURS_16(VideoFilter.CGA_16, Msg.PALETTE_16),
    /** The 15 colours of the ZX Spectrum: black, seven normal and seven bright. */
    ZX_SPECTRUM(VideoFilter.ZX, Msg.PALETTE_ZX);

    private static final VideoPalette[] ALL = values();
    private final int index;
    private final Msg label;

    VideoPalette(int index, Msg label) {
        this.index = index;
        this.label = label;
    }

    /** The {@link VideoFilter} palette index; meaningless for {@link #OFF}. */
    int index() { return index; }

    public Msg label() { return label; }

    public VideoPalette next() { return ALL[(ordinal() + 1) % ALL.length]; }
}
