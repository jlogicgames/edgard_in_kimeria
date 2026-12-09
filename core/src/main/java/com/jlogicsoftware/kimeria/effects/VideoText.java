package com.jlogicsoftware.kimeria.effects;

import com.jlogicsoftware.kimeria.localization.Msg;

/**
 * How much of a video mode (#905) the text, HUD and menus take. The ordinal is {@code uTextLevel} of {@code ui_filter.frag}: keep the
 * order. Each step adds to the one before: nothing, the palette, then the CRT scanlines, then the CRT vignette.
 */
public enum VideoText {
    OFF(Msg.OFF),
    LIGHT(Msg.TEXT_FILTER_LIGHT),
    MEDIUM(Msg.TEXT_FILTER_MEDIUM),
    FULL(Msg.TEXT_FILTER_FULL);

    private static final VideoText[] ALL = values();
    private final Msg label;

    VideoText(Msg label) {
        this.label = label;
    }

    public Msg label() { return label; }

    public VideoText next() { return ALL[(ordinal() + 1) % ALL.length]; }
}
