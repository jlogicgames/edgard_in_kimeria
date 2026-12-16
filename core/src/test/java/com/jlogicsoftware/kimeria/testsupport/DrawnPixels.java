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
import java.util.ArrayDeque;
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
     * Whether every piece of the frame (pixels that touch at a side or a corner) still shows as one piece at {@code scale} screen px per world px with
     * nearest sampling, as the game shows it. A break thinner than one world px is none: two pixels that meet at a corner only can miss each other by
     * one sample, finer than any pixel of the drawing; a petal that comes loose leaves a gap of a whole pixel.
     */
    public boolean holdsTogether(int scale) {
        int margin = 2, w = (int) Math.ceil((right - left + 2 * margin) * scale), h = (int) Math.ceil((bottom - top + 2 * margin) * scale);
        int[][] pieces = new int[mask.length][mask[0].length];
        int count = label(mask, 1, pieces);
        Affine2 back = new Affine2(place).inv();
        for (int piece = 1; piece <= count; piece++) {
            boolean[][] seen = new boolean[h][w];
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                float wx = left - margin + (x + .5f) / scale, wy = top - margin + (y + .5f) / scale;
                int px = (int) Math.floor(back.m00 * wx + back.m01 * wy + back.m02), py = (int) Math.floor(back.m10 * wx + back.m11 * wy + back.m12);
                seen[y][x] = py >= 0 && py < mask.length && px >= 0 && px < mask[0].length && pieces[py][px] == piece;
            }
            if (label(seen, scale, new int[h][w]) != 1) return false;   // neighbours up to a gap of scale - 1 samples
        }
        return true;
    }

    /** Numbers the pieces of {@code picture} from 1 into {@code out}, pixels up to {@code reach} apart being neighbours; returns how many. */
    private static int label(boolean[][] picture, int reach, int[][] out) {
        int count = 0, h = picture.length, w = picture[0].length;
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) if (picture[y][x] && out[y][x] == 0) {
            out[y][x] = ++count;
            queue.add(new int[]{x, y});
            while (!queue.isEmpty()) {
                int[] at = queue.poll();
                for (int ny = Math.max(0, at[1] - reach); ny <= Math.min(h - 1, at[1] + reach); ny++)
                    for (int nx = Math.max(0, at[0] - reach); nx <= Math.min(w - 1, at[0] + reach); nx++)
                        if (picture[ny][nx] && out[ny][nx] == 0) { out[ny][nx] = count; queue.add(new int[]{nx, ny}); }
            }
        }
        return count;
    }
}
