package com.jlogicsoftware.kimeria.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.PixmapTextureData;

/**
 * A texture made at run time that survives a lost graphics context (D178): libGDX restores only managed textures, so this
 * one keeps its pixmap to upload it again, and disposes the pixmap with itself.
 */
final class KeptPixmapTexture extends Texture {
    private final Pixmap pixmap;

    KeptPixmapTexture(Pixmap pixmap) {
        super(new PixmapTextureData(pixmap, null, false, false, true));
        this.pixmap = pixmap;
    }

    @Override public void dispose() {
        if (pixmap.isDisposed()) return; // a second call does nothing
        super.dispose();
        pixmap.dispose();
    }
}
