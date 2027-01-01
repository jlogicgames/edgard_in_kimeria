package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Affine2;
import com.badlogic.gdx.math.Matrix4;

/**
 * A {@link Batch} that draws nothing and allocates nothing itself, so a frame loop through it measures only the
 * code under test. The colour and blend state are kept because game code reads them back (e.g. {@code getColor()}).
 */
public final class NoopBatch implements Batch {
    private final Color color = new Color(Color.WHITE);
    private final Matrix4 projection = new Matrix4(), transform = new Matrix4();
    private int srcFunc, dstFunc, srcAlpha, dstAlpha;
    private boolean blending = true, drawing;
    /** Optional log of the {@code draw(region, x, y, width, height)} calls, in order: set by {@link #record(int)}, null (and free) otherwise. */
    private TextureRegion[] drawnRegions;
    private float[] drawnX, drawnY, drawnWidth, drawnHeight, drawnAlpha, drawnRed;
    private int drawnCount;
    /** Optional log of the {@code draw(texture, x, y, width, height)} calls (flat rectangles) with the packed colour in force: set by {@link #recordRects(int)}, null (and free) otherwise. */
    private float[] rectX, rectY, rectWidth, rectHeight, rectColour;
    private int rectCount;
    /** Counts of the rotated region draws (the nine-argument form) and of the text vertex draws, and the last rotated draw's region, size, scale X and rotation; free, no log. */
    private int rotatedCount, vertexCount;
    /** The darkest red channel the batch held for a region draw since {@link #resetCounts()}: a body that burns draws darker. */
    private float minDrawnRed = 1;
    private TextureRegion lastRotatedRegion;
    private float lastRotatedWidth, lastRotatedScaleX, lastRotatedRotation;
    private final float[] rotations = new float[8], rotatedAlpha = new float[8];
    /** Where the first eight rotated region draws went and how large they were. */
    private final float[] rotatedX = new float[8], rotatedY = new float[8], rotatedWidth = new float[8], rotatedHeight = new float[8];
    /** Count and last width of the UV texture draws (the nine-argument texture form, a cropped region: the thread drawing in, #495). */
    private int croppedCount;
    private float lastCroppedWidth, lastCroppedY;

    public int croppedCount() { return croppedCount; }
    public float lastCroppedWidth() { return lastCroppedWidth; }
    public float lastCroppedY() { return lastCroppedY; }
    public float rotationOf(int i) { return rotations[i]; }

    /** The alpha the {@code i}th rotated draw was made with (a melting cut-out). */
    public float rotatedAlpha(int i) { return rotatedAlpha[i]; }
    public float rotatedX(int i) { return rotatedX[i]; }
    public float rotatedY(int i) { return rotatedY[i]; }
    public float rotatedWidth(int i) { return rotatedWidth[i]; }
    public float rotatedHeight(int i) { return rotatedHeight[i]; }

    public int rotatedCount() { return rotatedCount; }
    public int vertexDrawCount() { return vertexCount; }
    public TextureRegion lastRotatedRegion() { return lastRotatedRegion; }
    public float lastRotatedWidth() { return lastRotatedWidth; }
    public float lastRotatedScaleX() { return lastRotatedScaleX; }
    public float lastRotatedRotation() { return lastRotatedRotation; }
    /** Zeroes the rotated, vertex and cropped draw counts. */
    public void resetCounts() { rotatedCount = 0; vertexCount = 0; croppedCount = 0; minDrawnRed = 1; }
    public float minDrawnRed() { return minDrawnRed; }

    /** Starts logging up to {@code capacity} region draws (the five-argument form the tile layers use); clears an earlier log. */
    public void record(int capacity) { drawnRegions = new TextureRegion[capacity]; drawnX = new float[capacity]; drawnY = new float[capacity]; drawnWidth = new float[capacity]; drawnHeight = new float[capacity]; drawnAlpha = new float[capacity]; drawnRed = new float[capacity]; drawnCount = 0; }
    /** Starts logging up to {@code capacity} texture rectangle draws (the four-number form flat quads use), each with the batch colour at the time; clears an earlier log. */
    public void recordRects(int capacity) { rectX = new float[capacity]; rectY = new float[capacity]; rectWidth = new float[capacity]; rectHeight = new float[capacity]; rectColour = new float[capacity]; rectCount = 0; }
    public int rectCount() { return rectCount; }
    public float rectX(int i) { return rectX[i]; }
    public float rectY(int i) { return rectY[i]; }
    public float rectWidth(int i) { return rectWidth[i]; }
    public float rectHeight(int i) { return rectHeight[i]; }
    /** The packed colour the batch held when rectangle {@code i} was drawn. */
    public float rectColour(int i) { return rectColour[i]; }
    public int drawnCount() { return drawnCount; }
    public TextureRegion drawnRegion(int i) { return drawnRegions[i]; }
    public float drawnX(int i) { return drawnX[i]; }
    public float drawnY(int i) { return drawnY[i]; }
    public float drawnWidth(int i) { return drawnWidth[i]; }
    public float drawnHeight(int i) { return drawnHeight[i]; }
    /** The batch colour's alpha in force when the i-th region was drawn. */
    public float drawnAlpha(int i) { return drawnAlpha[i]; }
    /** The red channel of the colour the {@code i}th recorded draw was made with (a dimmed icon is drawn with a grey tint). */
    public float drawnRed(int i) { return drawnRed[i]; }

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
    @Override public void draw(Texture texture, float x, float y, float width, float height, float u, float v, float u2, float v2) {
        croppedCount++; lastCroppedWidth = width; lastCroppedY = y;
    }
    @Override public void draw(Texture texture, float x, float y) { }
    @Override public void draw(Texture texture, float x, float y, float width, float height) {
        if (rectX != null && rectCount < rectX.length) { rectX[rectCount] = x; rectY[rectCount] = y; rectWidth[rectCount] = width; rectHeight[rectCount] = height; rectColour[rectCount++] = color.toFloatBits(); }
    }
    @Override public void draw(Texture texture, float[] spriteVertices, int offset, int count) { vertexCount++; }
    @Override public void draw(TextureRegion region, float x, float y) { }
    @Override public void draw(TextureRegion region, float x, float y, float width, float height) {
        minDrawnRed = Math.min(minDrawnRed, color.r);
        if (drawnRegions != null && drawnCount < drawnRegions.length) { drawnRegions[drawnCount] = region; drawnX[drawnCount] = x; drawnWidth[drawnCount] = width; drawnHeight[drawnCount] = height; drawnAlpha[drawnCount] = color.a; drawnRed[drawnCount] = color.r; drawnY[drawnCount++] = y; }
    }
    @Override public void draw(TextureRegion region, float x, float y, float originX, float originY, float width, float height,
        float scaleX, float scaleY, float rotation) {
        minDrawnRed = Math.min(minDrawnRed, color.r);
        if (rotatedCount < rotations.length) {
            rotations[rotatedCount] = rotation;
            rotatedAlpha[rotatedCount] = color.a;
            rotatedX[rotatedCount] = x; rotatedY[rotatedCount] = y; rotatedWidth[rotatedCount] = width; rotatedHeight[rotatedCount] = height;
        }
        rotatedCount++; lastRotatedRegion = region; lastRotatedWidth = width; lastRotatedScaleX = scaleX; lastRotatedRotation = rotation;
    }
    @Override public void draw(TextureRegion region, float x, float y, float originX, float originY, float width, float height,
        float scaleX, float scaleY, float rotation, boolean clockwise) { }
    @Override public void draw(TextureRegion region, float width, float height, Affine2 transform) { }
    @Override public void flush() { }
    @Override public void disableBlending() { blending = false; }
    @Override public void enableBlending() { blending = true; }
    @Override public void setBlendFunction(int src, int dst) { srcFunc = srcAlpha = src; dstFunc = dstAlpha = dst; }
    @Override public void setBlendFunctionSeparate(int src, int dst, int alphaSrc, int alphaDst) {
        srcFunc = src; dstFunc = dst; srcAlpha = alphaSrc; dstAlpha = alphaDst;
    }
    @Override public int getBlendSrcFunc() { return srcFunc; }
    @Override public int getBlendDstFunc() { return dstFunc; }
    @Override public int getBlendSrcFuncAlpha() { return srcAlpha; }
    @Override public int getBlendDstFuncAlpha() { return dstAlpha; }
    @Override public Matrix4 getProjectionMatrix() { return projection; }
    @Override public Matrix4 getTransformMatrix() { return transform; }
    @Override public void setProjectionMatrix(Matrix4 matrix) { projection.set(matrix); }
    @Override public void setTransformMatrix(Matrix4 matrix) { transform.set(matrix); }
    @Override public void setShader(ShaderProgram shader) { }
    @Override public ShaderProgram getShader() { return null; }
    @Override public boolean isBlendingEnabled() { return blending; }
    @Override public boolean isDrawing() { return drawing; }
    @Override public void dispose() { }
}
