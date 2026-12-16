package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Affine2;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Where the opaque pixels of the last region {@link DrawLog} saw are in the world (#1055): the cell of the shipped sheet, put through the very numbers the
 * game drew it with (place, origin, mirror, rotation or shear), so a test sees a rotated corner under the floor or a petal off its stem as the player would.
 * World Y grows downward.
 */
public final class DrawnPixels {
    private static final Map<String, BufferedImage> SHEETS = new HashMap<>();
    /** The edges of every opaque pixel's corners in the world. */
    public final float left, right, top, bottom;
    private static final int SAMPLES = 4;
    private final boolean[][] mask;
    private final Affine2 place;

    public DrawnPixels(DrawLog log, int width, int height) {
        TextureRegion region = log.lastRegion;
        mask = mask((HeadlessLevelHarness.CellRegion) region, width, height);
        place = new Affine2(log.lastPlace);
        float l = Float.MAX_VALUE, r = -Float.MAX_VALUE, t = Float.MAX_VALUE, b = -Float.MAX_VALUE;
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) if (mask[y][x])
            for (int c = 0; c < 4; c++) {
                float cx = x + (c & 1), cy = y + (c >> 1);
                float wx = place.m00 * cx + place.m01 * cy + place.m02, wy = place.m10 * cx + place.m11 * cy + place.m12;
                l = Math.min(l, wx); r = Math.max(r, wx); t = Math.min(t, wy); b = Math.max(b, wy);
            }
        left = l; right = r; top = t; bottom = b;
    }

    private static boolean[][] mask(HeadlessLevelHarness.CellRegion cell, int width, int height) {
        BufferedImage sheet = SHEETS.computeIfAbsent(cell.path, path -> {
            Path p = Path.of("").toAbsolutePath();
            while (p != null && !Files.isRegularFile(p.resolve("assets").resolve(path))) p = p.getParent();
            try { return ImageIO.read(new File(p + "/assets/" + path)); } catch (IOException e) { throw new UncheckedIOException(e); }
        });
        boolean[][] out = new boolean[height][width];
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) out[y][x] = sheet.getRGB((int) cell.sheetX + x, (int) cell.sheetY + y) >>> 24 >= 128;
        return out;
    }

    /**
     * How far (px) the drawing is from a floor at {@code floor} whose top runs from {@code from} to {@code to}: the shortest way from any of its pixels to
     * that top, 0 when it touches; less than 0, how deep it is under it.
     */
    public float offFloor(float floor, float from, float to) {
        float nearest = Float.MAX_VALUE, deepest = 0;
        for (int y = 0; y < mask.length; y++) for (int x = 0; x < mask[0].length; x++) if (mask[y][x])
            for (int i = 0; i <= SAMPLES; i++) for (int j = 0; j <= SAMPLES; j++) {
                float cx = x + i / (float) SAMPLES, cy = y + j / (float) SAMPLES;
                float wx = place.m00 * cx + place.m01 * cy + place.m02, wy = place.m10 * cx + place.m11 * cy + place.m12;
                float aside = Math.max(0, Math.max(from - wx, wx - to));
                if (aside == 0) deepest = Math.max(deepest, wy - floor);
                nearest = Math.min(nearest, (float) Math.hypot(aside, floor - wy));
            }
        return deepest > 0 ? -deepest : nearest;
    }
}
