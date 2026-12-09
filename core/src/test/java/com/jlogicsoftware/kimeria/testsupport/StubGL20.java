package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.graphics.GL20;

import java.nio.Buffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A GL that does nothing and allocates nothing per call, so shader programs, frame buffers and a real {@code SpriteBatch} run headless
 * and a frame through them can be measured (the proxy stubs of the other tests allocate on every call). Shaders "compile" without
 * being read: this proves no GLSL, only the Java around it. {@link #draws} counts the draw calls made with one shader, and
 * {@link #reject} makes a shader fail to compile, as on a driver that cannot take it. {@link #uniforms} lists every uniform name a program asked for,
 * and {@link #sent} gives back what a program was given for one of them (float, int and vec3 array uniforms; not matrices).
 */
public final class StubGL20 implements GL20 {
    public final List<String> uniforms = new ArrayList<>();
    /** A fragment shader whose source contains this text does not compile; null accepts every shader. */
    public String reject;
    private static final int MAX_IDS = 256; // shaders and programs of one test; plain arrays, so that a draw call allocates nothing
    private final String[] shaderSource = new String[MAX_IDS], programSource = new String[MAX_IDS];
    private final int[] programDraws = new int[MAX_IDS];
    private int ids, program, framebuffer;
    private static final int MAX_UNIFORM_FLOATS = 48, VEC3 = 3; // the longest uniform here is the vec3 uPal[16]
    private static final int SCREEN = 0, OFF_SCREEN = 1, TARGETS = 2;

    /** One uniform of one program: what it was last given with the screen bound and with a frame buffer bound. */
    private static final class Uniform {
        final String name;
        final int program;
        final float[][] value = new float[TARGETS][MAX_UNIFORM_FLOATS];
        final int[] length = new int[TARGETS];

        Uniform(String name, int program) {
            this.name = name;
            this.program = program;
        }
    }

    private final List<Uniform> locations = new ArrayList<>(); // by uniform location; grows on a first look-up only

    /** Forgets every value, so that {@link #sent} reports only what comes after. */
    public void forgetSent() {
        for (Uniform uniform : locations) uniform.length[SCREEN] = uniform.length[OFF_SCREEN] = 0;
    }

    /**
     * The value last given to uniform {@code name} of the program whose sources contain {@code marker}, while that program was in use
     * and a frame buffer ({@code offScreen}) or the screen was bound; null if it got none.
     */
    public float[] sent(String marker, String name, boolean offScreen) {
        int target = offScreen ? OFF_SCREEN : SCREEN;
        for (Uniform uniform : locations) {
            if (uniform.length[target] > 0 && uniform.name.equals(name) && programSource[uniform.program].contains(marker)) {
                return Arrays.copyOf(uniform.value[target], uniform.length[target]);
            }
        }
        return null;
    }

    /** Where the value for a location goes now, or null: as on a real driver, only the program in use takes it. */
    private float[] slot(int location, int length) {
        if (location < 0 || location >= locations.size() || locations.get(location).program != program) return null;
        Uniform uniform = locations.get(location);
        int target = framebuffer == 0 ? SCREEN : OFF_SCREEN;
        uniform.length[target] = length;
        return uniform.value[target];
    }

    /** Draw calls so far with the program whose sources contain {@code marker}. */
    public int draws(String marker) {
        int total = 0;
        for (int id = 0; id < MAX_IDS; id++) if (programSource[id] != null && programSource[id].contains(marker)) total += programDraws[id];
        return total;
    }


    @Override public void glActiveTexture(int a0) { }
    @Override public void glBindTexture(int a0, int a1) { }
    @Override public void glBlendFunc(int a0, int a1) { }
    @Override public void glClear(int a0) { }
    @Override public void glClearColor(float a0, float a1, float a2, float a3) { }
    @Override public void glClearDepthf(float a0) { }
    @Override public void glClearStencil(int a0) { }
    @Override public void glColorMask(boolean a0, boolean a1, boolean a2, boolean a3) { }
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
    @Override public void glDisable(int a0) { }
    @Override public void glDrawArrays(int a0, int a1, int a2) { }
    @Override public void glDrawElements(int a0, int a1, int a2, Buffer a3) { programDraws[program]++; }
    @Override public void glEnable(int a0) { }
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
    @Override public void glScissor(int a0, int a1, int a2, int a3) { }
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
    @Override public void glBindFramebuffer(int a0, int a1) { framebuffer = a1; }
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
    @Override public void glDrawElements(int a0, int a1, int a2, int a3) { programDraws[program]++; }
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
        uniforms.add(a1);
        locations.add(new Uniform(a1, a0));
        return locations.size() - 1;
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
    @Override public void glUniform1f(int a0, float a1) {
        float[] value = slot(a0, 1);
        if (value != null) value[0] = a1;
    }
    @Override public void glUniform1fv(int a0, int a1, FloatBuffer a2) { }
    @Override public void glUniform1fv(int a0, int a1, float[] a2, int a3) { }
    @Override public void glUniform1i(int a0, int a1) {
        float[] value = slot(a0, 1);
        if (value != null) value[0] = a1;
    }
    @Override public void glUniform1iv(int a0, int a1, IntBuffer a2) { }
    @Override public void glUniform1iv(int a0, int a1, int[] a2, int a3) { }
    @Override public void glUniform2f(int a0, float a1, float a2) {
        float[] value = slot(a0, 2);
        if (value == null) return;
        value[0] = a1;
        value[1] = a2;
    }
    @Override public void glUniform2fv(int a0, int a1, FloatBuffer a2) { }
    @Override public void glUniform2fv(int a0, int a1, float[] a2, int a3) { }
    @Override public void glUniform2i(int a0, int a1, int a2) { }
    @Override public void glUniform2iv(int a0, int a1, IntBuffer a2) { }
    @Override public void glUniform2iv(int a0, int a1, int[] a2, int a3) { }
    @Override public void glUniform3f(int a0, float a1, float a2, float a3) { }
    @Override public void glUniform3fv(int a0, int a1, FloatBuffer a2) { }
    @Override public void glUniform3fv(int a0, int a1, float[] a2, int a3) {
        float[] value = slot(a0, a1 * VEC3);
        if (value != null) System.arraycopy(a2, a3, value, 0, a1 * VEC3);
    }
    @Override public void glUniform3i(int a0, int a1, int a2, int a3) { }
    @Override public void glUniform3iv(int a0, int a1, IntBuffer a2) { }
    @Override public void glUniform3iv(int a0, int a1, int[] a2, int a3) { }
    @Override public void glUniform4f(int a0, float a1, float a2, float a3, float a4) { }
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
