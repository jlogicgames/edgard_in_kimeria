package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;

/**
 * The closed book (#921, #903, D217): one picture ({@code assets/images/ui/book-cover.png}, composed by {@code tools/book_cover.py}
 * from hand-typed grids) at one place on the 640x360 screen, with the title in gilt under its arms. The web loading screen
 * ({@link LoadingScene}) and the web start screen both draw it through this class, so nothing moves when loading ends; the book
 * closes on it after the ending in every build ({@link Endpaper}).
 * The region is flipped for the Y-down screen camera; drawing allocates nothing.
 */
public final class BookCover {
    public static final String ART = "images/ui/book-cover.png";
    /** The picture's left and top edge on the screen and its size (the {@code BOOK_COVER_*} constants of {@code tools/sprite_layouts.py}). */
    public static final int X = 188, Y = 10, WIDTH = 264, HEIGHT = 316;
    /** The title's top (from the top of the screen) and the width it is centred and wrapped in. */
    public static final float TITLE_TOP = 252f, TITLE_WIDTH = 224f;
    /** The title's gilt: at least 4.5:1 on the leather ({@code BookContrastTest}). */
    public static final Color GILT = new Color(0xd8c08aff);
    /**
     * The line under the book, on the black: "Play" on the start screen at {@link FontSizes#TITLE} (the author, 2026-12-10: at 12 px
     * it could not be seen on a phone), the progress bar while loading.
     */
    public static final float PLAY_TOP = 332f;

    private final TextureRegion region;

    /** The cover over a region already cut and flipped for the Y-down projection. */
    public BookCover(TextureRegion region) {
        this.region = region;
    }

    public BookCover(Assets assets) {
        this(assets.region(ART, 0, 0, WIDTH, HEIGHT));
    }

    /**
     * The cover, or null when its picture cannot be loaded (#921): the start screen then shows the title and "Play" on the black
     * and the game starts as it does with the picture; the ending closes to the title on the black (#904).
     */
    public static BookCover orNull(Assets assets) {
        try {
            return new BookCover(assets);
        } catch (RuntimeException failure) {
            Gdx.app.error("BookCover", "the cover could not be loaded: " + failure.getMessage());
            return null;
        }
    }

    /** The cover over the picture's own texture, which gets Nearest filtering (the loading screen has no {@link Assets} yet). */
    public static BookCover of(Texture texture) {
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        TextureRegion region = new TextureRegion(texture, 0, 0, WIDTH, HEIGHT);
        region.flip(false, true);
        return new BookCover(region);
    }

    public void draw(Batch batch) {
        batch.draw(region, X, Y, WIDTH, HEIGHT);
    }
}
