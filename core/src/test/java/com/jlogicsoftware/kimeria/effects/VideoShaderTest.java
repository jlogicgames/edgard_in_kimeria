package com.jlogicsoftware.kimeria.effects;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.StubGL20;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The shaders of the video modes (#905): both load through {@link Shaders}, and the uniforms {@link VideoFilter} sets are the ones
 * they declare. Headless, so no GLSL is compiled here (the stub GL accepts any source): compiling is checked in the running game.
 */
class VideoShaderTest {
    /** Marks the start of the video block in {@code screen_effects.frag}; the uniforms above it belong to the glitch and the ripple. */
    private static final String VIDEO_BLOCK = "#905 video modes: uniforms";
    private static final Pattern UNIFORM = Pattern.compile("^uniform\\s+\\w+\\s+(\\w+)", Pattern.MULTILINE);

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final StubGL20 gl = new StubGL20();
    private Application previousApp;

    @BeforeEach void setUp() {
        harness.setUp();
        previousApp = Gdx.app;
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getType" -> Application.ApplicationType.Desktop;
                case "hashCode" -> System.identityHashCode(proxy); // libGDX keys its managed shaders by the application
                case "equals" -> proxy == args[0];
                default -> null;
            });
        Gdx.gl = Gdx.gl20 = (GL20) gl;
    }

    @AfterEach void restore() {
        VideoFilter.set(VideoPalette.OFF, false, VideoText.OFF);
        Shaders.dispose();
        Gdx.app = previousApp;
        harness.restoreGlobals();
    }

    private static Set<String> declared(String file, String after) {
        String source = Gdx.files.internal("shaders/" + file).readString("UTF-8");
        int from = after == null ? 0 : source.indexOf(after);
        assertTrue(from >= 0, file + " lost the marker \"" + after + "\"");
        Matcher match = UNIFORM.matcher(source.substring(from));
        Set<String> names = new TreeSet<>();
        while (match.find()) names.add(match.group(1));
        names.remove("u_texture"); // SpriteBatch's own
        if (after != null) { // the shared shader's later uniforms outside the video block
            names.removeIf(name -> !source.substring(from, source.indexOf("float bayer4")).contains(name));
        }
        return names;
    }

    @Test void theScenePassSetsEveryUniformOfTheVideoBlock() {
        ShaderProgram shader = Shaders.load("screen_effects.frag");
        gl.uniforms.clear();
        VideoFilter.set(VideoPalette.COLOURS_16, true, VideoText.OFF);
        VideoFilter.applyScene(shader, 1920, 1080, true);
        assertEquals(declared("screen_effects.frag", VIDEO_BLOCK), new TreeSet<>(gl.uniforms));
    }

    @Test void theTextPassSetsEveryUniformOfItsShader() {
        ShaderProgram shader = Shaders.load("ui_filter.frag");
        gl.uniforms.clear();
        VideoFilter.set(VideoPalette.CGA_1, true, VideoText.FULL);
        VideoFilter.applyUi(shader, 0f, 0f, 3f);
        assertEquals(declared("ui_filter.frag", null), new TreeSet<>(gl.uniforms));
    }

    /** The scanline brightness of a pixel row, as {@code scanline()} in the shaders computes it, for a full depth. */
    private static double profile(int row, int rows) { return Math.sin(Math.PI * (row + VideoFilter.scanShift(rows)) / rows); }

    /** Every scale shows lines: 1280x720 (2) came out evenly dimmed, and a fractional scale beat against the pixels. */
    @Test void scanlinesShowAtEveryScale() {
        float[] scales = {0.6f, 1f, 1.5f, 1.83f, 2f, 2.17f, 2.5f, 3f, 4f, 6f};
        int[] expected = {2, 2, 2, 2, 2, 2, 3, 3, 4, 6};
        for (int i = 0; i < scales.length; i++) {
            int rows = VideoFilter.scanRows(scales[i]);
            assertEquals(expected[i], rows, "rows at scale " + scales[i]);
            double dark = 1, light = 0;
            for (int row = 0; row < rows; row++) {
                dark = Math.min(dark, profile(row, rows));
                light = Math.max(light, profile(row, rows));
            }
            assertTrue(light - dark >= 0.5, "lines at scale " + scales[i] + ": " + dark + " to " + light);
        }
    }
}
