package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.graphics.GL20;

import java.nio.Buffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * A GL that does nothing and allocates nothing per call, so shader programs, frame buffers and a real {@code SpriteBatch} run headless
 * and a frame through them can be measured (the proxy stubs of the other tests allocate on every call). Shaders "compile" without
 * being read: this proves no GLSL, only the Java around it. {@link #draws} counts the draw calls made with one shader,
 * {@link #bufferDraws} those of them into a frame buffer, and {@link #reject} makes a shader fail to compile, as on a driver that
 * cannot take it. {@link #uniforms} lists every uniform name a program asked for, {@link #uniform} and {@link #uniformArray} the value
 * one was last given.
 */
public final class StubGL20 implements GL20 {
    public final List<String> uniforms = new ArrayList<>();
    /** A fragment shader whose source contains this text does not compile; null accepts every shader. */
    public String reject;
    private static final int MAX_IDS = 256; // shaders and programs of one test; plain arrays, so that a draw call allocates nothing
    private final String[] shaderSource = new String[MAX_IDS], programSource = new String[MAX_IDS];
    private final int[] programDraws = new int[MAX_IDS], programBufferDraws = new int[MAX_IDS];
    private int ids, program, frameBuffer, bufferIndices;
    private static final int MAX_LOCATIONS = 1024; // one per name a program asked for
    private final int[] locationProgram = new int[MAX_LOCATIONS];
    private final float[] values = new float[MAX_LOCATIONS];
    private final float[][] arrays = new float[MAX_LOCATIONS][];

    /** Draw calls so far with the program whose sources contain {@code marker}. */
    public int draws(String marker) {
        int total = 0;
        for (int id = 0; id < MAX_IDS; id++) if (programSource[id] != null && programSource[id].contains(marker)) total += programDraws[id];
        return total;
    }

    /** Those of {@link #draws} that went into a frame buffer and not to the screen. */
    public int bufferDraws(String marker) {
        int total = 0;
        for (int id = 0; id < MAX_IDS; id++) if (programSource[id] != null && programSource[id].contains(marker)) total += programBufferDraws[id];
        return total;
    }

    /** Sprites a {@code SpriteBatch} has put into frame buffers so far, with any shader. */
    public int bufferSprites() { return bufferIndices / 6; }

    private int location(String marker, String name) {
        for (int i = 0; i < uniforms.size(); i++) {
            String source = programSource[locationProgram[i]];
            if (uniforms.get(i).equals(name) && source != null && source.contains(marker)) return i;
        }
        return -1;
    }

    /** The float or int the program whose sources contain {@code marker} was last given as {@code name}; NaN if none. */
    public float uniform(String marker, String name) {
        int at = location(marker, name);
        return at < 0 ? Float.NaN : values[at];
    }

    /** The float array, or the four floats of a vec4, last given like that; null if none. */
    public float[] uniformArray(String marker, String name) {
        int at = location(marker, name);
        return at < 0 ? null : arrays[at];
    }

    private boolean coloursOff;
    private int alphaIndices, scissors;

    /** The first clears of the screen since {@link #forgetScreenClears}: red, green, blue, 1 if clipped, then the clip's x, y, width, height. */
    private final float[][] screenClears = new float[8][8];
    private final float[] clearColour = new float[3], clip = new float[4];
    private boolean clipping;
    private int screenClearCount;

    public void forgetScreenClears() { screenClearCount = 0; }

    public int screenClearCount() { return screenClearCount; }

    public float[] screenClear(int index) { return screenClears[index]; }

    /** Whether draws write no colour now, only alpha. */
    public boolean coloursOff() { return coloursOff; }

    /** Sprites drawn so far that wrote only alpha. */
    public int alphaSprites() { return alphaIndices / 6; }

    /** How often a clip rectangle was set so far. */
    public int scissors() { return scissors; }

    private void countDraw(int indices) {
        if (coloursOff) alphaIndices += indices;
        programDraws[program]++;
        if (frameBuffer == 0) return;
        programBufferDraws[program]++;
        bufferIndices += indices;
    }

    @Override public void glActiveTexture(int a0) { }
    @Override public void glBindTexture(int a0, int a1) { }
    @Override public void glBlendFunc(int a0, int a1) { }
    @Override public void glClear(int a0) {
        if (frameBuffer != 0 || screenClearCount == screenClears.length) return;
        float[] clear = screenClears[screenClearCount++];
        System.arraycopy(clearColour, 0, clear, 0, 3);
        clear[3] = clipping ? 1 : 0;
        System.arraycopy(clip, 0, clear, 4, 4);
    }
    @Override public void glClearColor(float a0, float a1, float a2, float a3) { clearColour[0] = a0; clearColour[1] = a1; clearColour[2] = a2; }
    @Override public void glClearDepthf(float a0) { }
    @Override public void glClearStencil(int a0) { }
    @Override public void glColorMask(boolean a0, boolean a1, boolean a2, boolean a3) { coloursOff = !(a0 && a1 && a2); }
    @Override public void glCompressedTexImage2D(int a0, int a1, int a2, int a3, int a4, int a5, int a6, Buffer a7) { }
    @Override public void glCompressedTexSubImage2D(int a0, int a1, int a2, int a3, int a4, int a5, int a6, int a7, Buffer a8) { }
    @Override public void glCopyTexImage2D(int a0, int a1, int a2, int a3, int a4, int a5, int a6, int a7) { }
    @Override public void glCopyTexSubImage2D(int a0, int a1, int a2, int a3, int a4, int a5, int a6, int a7) { }
    @Override public void glCullFace(int a0) { }
    @Override public void glDeleteTextures(int a0, IntBuffer a1) { }
    @Override public void glDeleteTexture(int a0) { }
    @Override public void glDepthFunc(int a0) { }
    @Override public void glDepthMask(boolean a0) { }
    @Override public void glDepthRangef(float a0, float a1) { }
    @Override public void glDisable(int a0) { if (a0 == GL_SCISSOR_TEST) clipping = false; }
    @Override public void glDrawArrays(int a0, int a1, int a2) { }
    @Override public void glDrawElements(int a0, int a1, int a2, Buffer a3) { countDraw(a1); }
    @Override public void glEnable(int a0) { if (a0 == GL_SCISSOR_TEST) clipping = true; }
    @Override public void glFinish() { }
    @Override public void glFlush() { }
    @Override public void glFrontFace(int a0) { }
    @Override public void glGenTextures(int a0, IntBuffer a1) { }
    @Override public int glGenTexture() {
        return 1;
    }
    @Override public int glGetError() { return 0; }
    @Override public void glGetIntegerv(int a0, IntBuffer a1) { }
    @Override public String glGetString(int a0) { return ""; }
    @Override public void glHint(int a0, int a1) { }
    @Override public void glLineWidth(float a0) { }
    @Override public void glPixelStorei(int a0, int a1) { }
    @Override public void glPolygonOffset(float a0, float a1) { }
    @Override public void glReadPixels(int a0, int a1, int a2, int a3, int a4, int a5, Buffer a6) { }
    @Override public void glScissor(int a0, int a1, int a2, int a3) {
        scissors++;
        clip[0] = a0; clip[1] = a1; clip[2] = a2; clip[3] = a3;
    }
    @Override public void glStencilFunc(int a0, int a1, int a2) { }
    @Override public void glStencilMask(int a0) { }
    @Override public void glStencilOp(int a0, int a1, int a2) { }
    @Override public void glTexImage2D(int a0, int a1, int a2, int a3, int a4, int a5, int a6, int a7, Buffer a8) { }
    @Override public void glTexParameterf(int a0, int a1, float a2) { }
    @Override public void glTexSubImage2D(int a0, int a1, int a2, int a3, int a4, int a5, int a6, int a7, Buffer a8) { }
    @Override public void glViewport(int a0, int a1, int a2, int a3) { }
    @Override public void glAttachShader(int a0, int a1) {
        programSource[a0] = (programSource[a0] == null ? "" : programSource[a0]) + shaderSource[a1];
    }
    @Override public void glBindAttribLocation(int a0, int a1, String a2) { }
    @Override public void glBindBuffer(int a0, int a1) { }
    @Override public void glBindFramebuffer(int a0, int a1) { frameBuffer = a1; }
    @Override public void glBindRenderbuffer(int a0, int a1) { }
    @Override public void glBlendColor(float a0, float a1, float a2, float a3) { }
    @Override public void glBlendEquation(int a0) { }
    @Override public void glBlendEquationSeparate(int a0, int a1) { }
    @Override public void glBlendFuncSeparate(int a0, int a1, int a2, int a3) { }
    @Override public void glBufferData(int a0, int a1, Buffer a2, int a3) { }
    @Override public void glBufferSubData(int a0, int a1, int a2, Buffer a3) { }
    @Override public int glCheckFramebufferStatus(int a0) {
        return GL_FRAMEBUFFER_COMPLETE;
    }
    @Override public void glCompileShader(int a0) { }
    @Override public int glCreateProgram() {
        return ++ids;
    }
    @Override public int glCreateShader(int a0) {
        return ++ids;
    }
    @Override public void glDeleteBuffer(int a0) { }
    @Override public void glDeleteBuffers(int a0, IntBuffer a1) { }
    @Override public void glDeleteFramebuffer(int a0) { }
    @Override public void glDeleteFramebuffers(int a0, IntBuffer a1) { }
    @Override public void glDeleteProgram(int a0) { }
    @Override public void glDeleteRenderbuffer(int a0) { }
    @Override public void glDeleteRenderbuffers(int a0, IntBuffer a1) { }
    @Override public void glDeleteShader(int a0) { }
    @Override public void glDetachShader(int a0, int a1) { }
    @Override public void glDisableVertexAttribArray(int a0) { }
    @Override public void glDrawElements(int a0, int a1, int a2, int a3) { countDraw(a1); }
    @Override public void glEnableVertexAttribArray(int a0) { }
    @Override public void glFramebufferRenderbuffer(int a0, int a1, int a2, int a3) { }
    @Override public void glFramebufferTexture2D(int a0, int a1, int a2, int a3, int a4) { }
    @Override public int glGenBuffer() {
        return 1;
    }
    @Override public void glGenBuffers(int a0, IntBuffer a1) { }
    @Override public void glGenerateMipmap(int a0) { }
    @Override public int glGenFramebuffer() {
        return 1;
    }
    @Override public void glGenFramebuffers(int a0, IntBuffer a1) { }
    @Override public int glGenRenderbuffer() {
        return 1;
    }
    @Override public void glGenRenderbuffers(int a0, IntBuffer a1) { }
    @Override public String glGetActiveAttrib(int a0, int a1, IntBuffer a2, IntBuffer a3) { return ""; }
    @Override public String glGetActiveUniform(int a0, int a1, IntBuffer a2, IntBuffer a3) { return ""; }
    @Override public void glGetAttachedShaders(int a0, int a1, Buffer a2, IntBuffer a3) { }
    @Override public int glGetAttribLocation(int a0, String a1) { return 0; }
    @Override public void glGetBooleanv(int a0, Buffer a1) { }
    @Override public void glGetBufferParameteriv(int a0, int a1, IntBuffer a2) { }
    @Override public void glGetFloatv(int a0, FloatBuffer a1) { }
    @Override public void glGetFramebufferAttachmentParameteriv(int a0, int a1, int a2, IntBuffer a3) { }
    @Override public void glGetProgramiv(int a0, int a1, IntBuffer a2) {
        a2.put(0, a1 == GL_LINK_STATUS ? 1 : 0);
    }
    @Override public String glGetProgramInfoLog(int a0) { return ""; }
    @Override public void glGetRenderbufferParameteriv(int a0, int a1, IntBuffer a2) { }
    @Override public void glGetShaderiv(int a0, int a1, IntBuffer a2) {
        a2.put(0, reject != null && shaderSource[a0] != null && shaderSource[a0].contains(reject) ? 0 : 1);
    }
    @Override public String glGetShaderInfoLog(int a0) { return ""; }
    @Override public void glGetShaderPrecisionFormat(int a0, int a1, IntBuffer a2, IntBuffer a3) { }
    @Override public void glGetTexParameterfv(int a0, int a1, FloatBuffer a2) { }
    @Override public void glGetTexParameteriv(int a0, int a1, IntBuffer a2) { }
    @Override public void glGetUniformfv(int a0, int a1, FloatBuffer a2) { }
    @Override public void glGetUniformiv(int a0, int a1, IntBuffer a2) { }
    @Override public int glGetUniformLocation(int a0, String a1) {
        int location = uniforms.size();
        uniforms.add(a1);
        locationProgram[location] = a0;
        values[location] = Float.NaN;
        arrays[location] = null;
        return location;
    }
    @Override public void glGetVertexAttribfv(int a0, int a1, FloatBuffer a2) { }
    @Override public void glGetVertexAttribiv(int a0, int a1, IntBuffer a2) { }
    @Override public void glGetVertexAttribPointerv(int a0, int a1, Buffer a2) { }
    @Override public boolean glIsBuffer(int a0) { return false; }
    @Override public boolean glIsEnabled(int a0) { return false; }
    @Override public boolean glIsFramebuffer(int a0) { return false; }
    @Override public boolean glIsProgram(int a0) { return false; }
    @Override public boolean glIsRenderbuffer(int a0) { return false; }
    @Override public boolean glIsShader(int a0) { return false; }
    @Override public boolean glIsTexture(int a0) { return false; }
    @Override public void glLinkProgram(int a0) { }
    @Override public void glReleaseShaderCompiler() { }
    @Override public void glRenderbufferStorage(int a0, int a1, int a2, int a3) { }
    @Override public void glSampleCoverage(float a0, boolean a1) { }
    @Override public void glShaderBinary(int a0, IntBuffer a1, int a2, Buffer a3, int a4) { }
    @Override public void glShaderSource(int a0, String a1) { shaderSource[a0] = a1; }
    @Override public void glStencilFuncSeparate(int a0, int a1, int a2, int a3) { }
    @Override public void glStencilMaskSeparate(int a0, int a1) { }
    @Override public void glStencilOpSeparate(int a0, int a1, int a2, int a3) { }
    @Override public void glTexParameterfv(int a0, int a1, FloatBuffer a2) { }
    @Override public void glTexParameteri(int a0, int a1, int a2) { }
    @Override public void glTexParameteriv(int a0, int a1, IntBuffer a2) { }
    @Override public void glUniform1f(int a0, float a1) { values[a0] = a1; }
    @Override public void glUniform1fv(int a0, int a1, FloatBuffer a2) { }
    @Override public void glUniform1fv(int a0, int a1, float[] a2, int a3) { }
    @Override public void glUniform1i(int a0, int a1) { values[a0] = a1; }
    @Override public void glUniform1iv(int a0, int a1, IntBuffer a2) { }
    @Override public void glUniform1iv(int a0, int a1, int[] a2, int a3) { }
    @Override public void glUniform2f(int a0, float a1, float a2) { }
    @Override public void glUniform2fv(int a0, int a1, FloatBuffer a2) { }
    @Override public void glUniform2fv(int a0, int a1, float[] a2, int a3) { }
    @Override public void glUniform2i(int a0, int a1, int a2) { }
    @Override public void glUniform2iv(int a0, int a1, IntBuffer a2) { }
    @Override public void glUniform2iv(int a0, int a1, int[] a2, int a3) { }
    @Override public void glUniform3f(int a0, float a1, float a2, float a3) { }
    @Override public void glUniform3fv(int a0, int a1, FloatBuffer a2) { }
    @Override public void glUniform3fv(int a0, int a1, float[] a2, int a3) { arrays[a0] = a2; }
    @Override public void glUniform3i(int a0, int a1, int a2, int a3) { }
    @Override public void glUniform3iv(int a0, int a1, IntBuffer a2) { }
    @Override public void glUniform3iv(int a0, int a1, int[] a2, int a3) { }
    @Override public void glUniform4f(int a0, float a1, float a2, float a3, float a4) {
        float[] kept = arrays[a0];
        if (kept == null || kept.length != 4) arrays[a0] = kept = new float[4]; // once per uniform: a measured frame is warmed up first
        kept[0] = a1; kept[1] = a2; kept[2] = a3; kept[3] = a4;
    }
    @Override public void glUniform4fv(int a0, int a1, FloatBuffer a2) { }
    @Override public void glUniform4fv(int a0, int a1, float[] a2, int a3) { }
    @Override public void glUniform4i(int a0, int a1, int a2, int a3, int a4) { }
    @Override public void glUniform4iv(int a0, int a1, IntBuffer a2) { }
    @Override public void glUniform4iv(int a0, int a1, int[] a2, int a3) { }
    @Override public void glUniformMatrix2fv(int a0, int a1, boolean a2, FloatBuffer a3) { }
    @Override public void glUniformMatrix2fv(int a0, int a1, boolean a2, float[] a3, int a4) { }
    @Override public void glUniformMatrix3fv(int a0, int a1, boolean a2, FloatBuffer a3) { }
    @Override public void glUniformMatrix3fv(int a0, int a1, boolean a2, float[] a3, int a4) { }
    @Override public void glUniformMatrix4fv(int a0, int a1, boolean a2, FloatBuffer a3) { }
    @Override public void glUniformMatrix4fv(int a0, int a1, boolean a2, float[] a3, int a4) { }
    @Override public void glUseProgram(int a0) { program = a0; }
    @Override public void glValidateProgram(int a0) { }
    @Override public void glVertexAttrib1f(int a0, float a1) { }
    @Override public void glVertexAttrib1fv(int a0, FloatBuffer a1) { }
    @Override public void glVertexAttrib2f(int a0, float a1, float a2) { }
    @Override public void glVertexAttrib2fv(int a0, FloatBuffer a1) { }
    @Override public void glVertexAttrib3f(int a0, float a1, float a2, float a3) { }
    @Override public void glVertexAttrib3fv(int a0, FloatBuffer a1) { }
    @Override public void glVertexAttrib4f(int a0, float a1, float a2, float a3, float a4) { }
    @Override public void glVertexAttrib4fv(int a0, FloatBuffer a1) { }
    @Override public void glVertexAttribPointer(int a0, int a1, int a2, boolean a3, int a4, Buffer a5) { }
    @Override public void glVertexAttribPointer(int a0, int a1, int a2, boolean a3, int a4, int a5) { }
}
