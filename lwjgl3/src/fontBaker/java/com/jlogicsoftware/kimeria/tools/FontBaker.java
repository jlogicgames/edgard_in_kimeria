package com.jlogicsoftware.kimeria.tools;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.PixmapPacker;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.tools.bmfont.BitmapFontWriter;
import com.jlogicsoftware.kimeria.localization.FontCharacters;

/**
 * Dev-only tool, not shipped with the game: bakes {@code fonts/LioraChip10x12_261101.ttf}
 * to plain bitmap font files (one {@code .fnt} + {@code .png} pair per size)
 * under {@code assets/fonts/generated/}, at every size the game actually
 * uses (see {@link #SIZES} -- keep in sync with the {@code assets.font(...)}
 * call sites in {@code Overlay}/{@code Hud}).
 *
 * <p>Why bake instead of generating at runtime like a typical libGDX/FreeType
 * setup: the TeaVM/web build (see the {@code web} module) can't run
 * FreeTypeFontGenerator at all -- there's no browser port of FreeType. Baking
 * once here means every platform, including this desktop one, loads the same
 * plain bitmap font files, so there's no separate code path to maintain for
 * the web build.
 *
 * <p>Run with {@code ./gradlew lwjgl3:bakeFonts} after changing the font
 * file, catalog text, or {@link FontCharacters}.
 */
public class FontBaker extends ApplicationAdapter {
    private static final int[] SIZES = FontCharacters.SIZES;
    /** D185 (#771): Liora Chip 10x12 (OFL-1.1, Reserved Font Name "Liora"), so its baked files are named KimeriaChip. */
    static final String SOURCE = "fonts/LioraChip10x12_261101.ttf";
    private static final int PAGE_SIZE = 512;
    /** Line height at 12 px, in pixels; scaled with the size. */
    private static final int LINE_NUMERATOR = 15;
    private String characters;

    public static void main(String[] args) {
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        new HeadlessApplication(new FontBaker(), config);
    }

    @Override
    public void create() {
        LocalizationCheck.catalogs();
        characters = FontCharacters.required(LocalizationCheck::source);
        LocalizationCheck.sourceGlyphs(characters);
        Gdx.files.local("fonts/generated").mkdirs();
        for (int size : SIZES) {
            bake(size);
        }
        LocalizationCheck.bitmapGlyphs(characters);
        System.out.println("Baked " + SIZES.length + " font size(s) to assets/fonts/generated/");
        Gdx.app.exit();
    }

    private void bake(int size) {
        String name = "KimeriaChip-" + size;
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(Gdx.files.internal(SOURCE));
        PixmapPacker packer = new PixmapPacker(PAGE_SIZE, PAGE_SIZE, Pixmap.Format.RGBA8888, 2, false);

        FreeTypeFontGenerator.FreeTypeFontParameter param = new FreeTypeFontGenerator.FreeTypeFontParameter();
        param.size = size;
        param.characters = characters;
        param.hinting = FreeTypeFontGenerator.Hinting.Full;
        param.packer = packer;

        FreeTypeFontGenerator.FreeTypeBitmapFontData data = generator.generateData(param);
        // The face's own line is 16 px at 12 (ascent and descent with room for accents and ogoneks); 15 is the least that keeps a line's
        // lowest descender (to 14 + 1) clear of the next line's accent (from 1): 1.25 of the size, 30 at 24 (D185).
        data.lineHeight = size * LINE_NUMERATOR / 12f;

        String[] pageRefs = BitmapFontWriter.writePixmaps(packer.getPages(), Gdx.files.local("fonts/generated"), name);
        BitmapFontWriter.writeFont(data, pageRefs, Gdx.files.local("fonts/generated/" + name + ".fnt"),
            new BitmapFontWriter.FontInfo(name, size), PAGE_SIZE, PAGE_SIZE);

        generator.dispose();
        packer.dispose();
        System.out.println("  " + name + ".fnt (" + pageRefs.length + " page(s))");
    }
}
