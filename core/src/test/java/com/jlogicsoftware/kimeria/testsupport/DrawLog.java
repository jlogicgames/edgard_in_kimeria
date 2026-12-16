package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Affine2;
import com.badlogic.gdx.math.Matrix4;

import java.util.ArrayList;
import java.util.List;

/**
 * A {@link Batch} that draws nothing and writes down every region draw, whatever its form: the picture (the sheet and the cell the stub
 * assets cut it from), the place, the size, the origin, the scale, the rotation and the packed colour in force (each number as the hex of its bits). {@link #frame()} gives the
 * calls since {@link #clear()} as lines, {@link #hash()} a running hash of all of them; the batch colour is kept as the game reads it back.
 */
public final class DrawLog implements Batch {
    private final Color color = new Color(Color.WHITE);
    private final Matrix4 projection = new Matrix4(), transform = new Matrix4();
    private final List<String> lines = new ArrayList<>();
    private long hash;
    private boolean drawing;
    /** The last region drawn, and where its picture's px (x, y from the frame's top left) are in the world ({@link DrawnPixels}). */
    public TextureRegion lastRegion;
    public final Affine2 lastPlace = new Affine2();

    /** Forgets the hash as well as the lines: the start of a scene. */
    public void reset() { hash = 0; clear(); }
    public void clear() { lines.clear(); darkest = 1; }
    /** The draws since the last {@link #clear()}, one line each. */
    public List<String> frame() { return lines; }
    /** The numbers of those draws whose sheet's path holds {@code sheet}: x, y, w, h first for a plain draw, w negative when it is mirrored. */
    public List<float[]> drawsOf(String sheet) {
        List<float[]> found = new ArrayList<>();
        for (String line : lines) {
            String[] words = line.split(" ");
            if (!words[0].contains(sheet)) continue;
            float[] numbers = new float[words.length - 3]; // without the picture and the colour
            for (int i = 0; i < numbers.length; i++) numbers[i] = Float.intBitsToFloat(Integer.parseUnsignedInt(words[i + 1], 16));
            found.add(numbers);
        }
        return found;
    }
    /** A hash of every draw since the last {@link #reset()} (the order counts). */
    public long hash() { return hash; }
    /** The batch colour as it stands now. */
    public float packed() { return color.toFloatBits(); }
    /** The smallest red channel the colour held for a region draw since {@link #clear()}. */
    public float darkest = 1;

    private static String name(TextureRegion r) {
        return r instanceof HeadlessLevelHarness.CellRegion c ? c.path + "@" + c.sheetX + "," + c.sheetY : "?";
    }

    /** A float as the hex of its bits: {@code Float.toString} does not print the same digits on every JDK (17 against 25), the bits do. */
    private static String bits(float f) { return Integer.toHexString(Float.floatToRawIntBits(f)); }

    private void note(TextureRegion r, float... v) {
        StringBuilder s = new StringBuilder(name(r));
        for (float f : v) s.append(' ').append(bits(f));
        s.append(" colour ").append(bits(color.toFloatBits()));
        lines.add(s.toString());
        hash = hash * 1000003L + s.toString().hashCode();
        darkest = Math.min(darkest, color.r);
    }

    @Override public void begin() { drawing = true; }
    @Override public void end() { drawing = false; }
    @Override public void setColor(Color tint) { color.set(tint); }
    @Override public void setColor(float r, float g, float b, float a) { color.set(r, g, b, a); }
    @Override public Color getColor() { return color; }
    @Override public void setPackedColor(float packedColor) { Color.abgr8888ToColor(color, packedColor); }
    @Override public float getPackedColor() { return color.toFloatBits(); }
    @Override public void draw(Texture texture, float x, float y, float originX, float originY, float width, float height,
        float scaleX, float scaleY, float rotation, int srcX, int srcY, int srcWidth, int srcHeight, boolean flipX, boolean flipY) { }
    @Override public void draw(Texture texture, float x, float y, float width, float height, int srcX, int srcY,
        int srcWidth, int srcHeight, boolean flipX, boolean flipY) { }
    @Override public void draw(Texture texture, float x, float y, int srcX, int srcY, int srcWidth, int srcHeight) { }
    @Override public void draw(Texture texture, float x, float y, float width, float height, float u, float v, float u2, float v2) { }
    @Override public void draw(Texture texture, float x, float y) { }
    @Override public void draw(Texture texture, float x, float y, float width, float height) { }
    @Override public void draw(Texture texture, float[] spriteVertices, int offset, int count) { }
    @Override public void draw(TextureRegion region, float x, float y) { note(region, x, y); }
    @Override public void draw(TextureRegion region, float x, float y, float width, float height) {
        note(region, x, y, width, height);
        lastRegion = region;
        lastPlace.setToTrnScl(x, y, width < 0 ? -1 : 1, 1);   // a negative width mirrors the frame about x
    }
    @Override public void draw(TextureRegion region, float x, float y, float originX, float originY, float width, float height,
        float scaleX, float scaleY, float rotation) {
        note(region, x, y, originX, originY, width, height, scaleX, scaleY, rotation);
        lastRegion = region;
        lastPlace.setToTrnRotScl(x + originX, y + originY, rotation, scaleX, scaleY).translate(-originX, -originY);
    }
    @Override public void draw(TextureRegion region, float x, float y, float originX, float originY, float width, float height,
        float scaleX, float scaleY, float rotation, boolean clockwise) { note(region, x, y, originX, originY, width, height, scaleX, scaleY, rotation); }
    @Override public void draw(TextureRegion region, float width, float height, Affine2 place) {
        note(region, width, height, place.m00, place.m01, place.m02, place.m10, place.m11, place.m12);
        lastRegion = region;
        lastPlace.set(place);
    }
    @Override public void flush() { }
    @Override public void disableBlending() { }
    @Override public void enableBlending() { }
    @Override public void setBlendFunction(int src, int dst) { }
    @Override public void setBlendFunctionSeparate(int src, int dst, int alphaSrc, int alphaDst) { }
    @Override public int getBlendSrcFunc() { return 0; }
    @Override public int getBlendDstFunc() { return 0; }
    @Override public int getBlendSrcFuncAlpha() { return 0; }
    @Override public int getBlendDstFuncAlpha() { return 0; }
    @Override public Matrix4 getProjectionMatrix() { return projection; }
    @Override public Matrix4 getTransformMatrix() { return transform; }
    @Override public void setProjectionMatrix(Matrix4 matrix) { projection.set(matrix); }
    @Override public void setTransformMatrix(Matrix4 matrix) { transform.set(matrix); }
    @Override public void setShader(ShaderProgram shader) { }
    @Override public ShaderProgram getShader() { return null; }
    @Override public boolean isBlendingEnabled() { return true; }
    @Override public boolean isDrawing() { return drawing; }
    @Override public void dispose() { }
}
