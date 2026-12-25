package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.ui.Overlay;

/** An overlay that cuts no words, for a test with no font: a level's exit opens the map, which cuts its names (D318). */
public final class WordlessOverlay extends Overlay {
    static { com.badlogic.gdx.utils.GdxNativesLoader.load(); } // the text projection is a libGDX matrix

    public WordlessOverlay(Assets assets) { super(assets, 640, 360, null); }
    @Override public BitmapFontCache textBlock(String text, float x, float y, float width, int align, Color color) { return null; }
    @Override public BitmapFontCache headingBlock(String text, float x, float y, float width, Color color) { return null; }
}
