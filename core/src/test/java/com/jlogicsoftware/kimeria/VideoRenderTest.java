package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Audio;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.backends.headless.mock.graphics.MockGraphics;
import com.badlogic.gdx.files.FileHandle;
import com.jlogicsoftware.kimeria.effects.RippleEffect;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.effects.VideoFilter;
import com.jlogicsoftware.kimeria.effects.VideoPalette;
import com.jlogicsoftware.kimeria.effects.VideoText;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.StubGL20;
import com.jlogicsoftware.kimeria.ui.HealerDialogue;
import com.jlogicsoftware.kimeria.world.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Whole frames of the real {@link KimeriaGame}, from {@code create()} through {@code render()}, on a GL that draws nothing but notes
 * which shader each draw call used and which uniforms it was given: the video modes (#905, D214) reach the picture and the text with
 * the values of the active mode, the default frame takes neither shader, and a driver that rejects the scene shader costs the effect,
 * not the game. What the shaders draw is not tested here.
 */
class VideoRenderTest {
    /** Names only one shader declares, so each marks its own program. */
    private static final String SCENE = "uRippleCenter", TEXT = "uTextLevel";
    private static final int WIDTH = 1280, HEIGHT = 720;
    /** forest-1: no tutorial tale opens on a run there. */
    private static final int LEVEL = 1;
    /** A letterboxed high-density window: 960 x 540 of 960 x 600 at two pixels each, so three backbuffer pixels per logical pixel. */
    private static final int DENSE_WIDTH = 960, DENSE_HEIGHT = 600, DENSITY = 2;
    private static final float PICTURE_W = 1920f, PICTURE_H = 1080f, PICTURE_SCALE = 3f, LETTERBOX = 60f;
    private static final float LOGICAL_W = 640f, LOGICAL_H = 360f;
    private static final float SCAN_DEPTH = 0.25f, SCAN_SHIFT = 0.5f, MASK = 0.25f, BLEED = 0.5f, VIGNETTE = 0.35f;
    private static final float LIFT_4 = 0.6f, LIFT_16 = 0.8f, DITHER_4 = 0.5f, DITHER_16 = 0.15f;
    private static final int RGB = 3, FOUR = 4, SIXTEEN = 16;
    /** The second colour of each palette tried, which tells them apart: CGA cyan and the dark blue of the 16 colours. */
    private static final float[] CYAN = {0x55 / 255f, 1f, 1f}, DARK_BLUE = {0f, 0f, 0xAA / 255f};
    private static final float EPSILON = 1e-6f;
    private static final boolean SCREEN = false, BUFFER = true;

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final StubGL20 gl = new StubGL20();
    private Audio previousAudio;
    private KimeriaGame game;
    private int width = WIDTH, height = HEIGHT, density = 1;

    private static <T> T silent(Class<T> type) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> switch (method.getName()) {
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            case "newMusic" -> silent(Music.class);
            case "newSound" -> silent(Sound.class);
            default -> {
                Class<?> result = method.getReturnType();
                yield result == boolean.class ? (Object) false : result == int.class ? (Object) 0 : result == long.class ? (Object) 0L
                    : result == float.class ? (Object) 0f : null;
            }
        }));
    }

    @BeforeEach void setUp() {
        harness.setUp();
        previousAudio = Gdx.audio;
        Gdx.audio = silent(Audio.class);
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getType" -> Application.ApplicationType.HeadlessDesktop;
                case "getPreferences" -> new HeadlessPreferences(new FileHandle(directory.resolve("settings.xml").toFile()));
                case "hashCode" -> System.identityHashCode(proxy); // libGDX keys its managed objects by the application
                case "equals" -> proxy == args[0];
                default -> null;
            });
        Gdx.graphics = new MockGraphics() {
            @Override public int getWidth() { return width; }
            @Override public int getHeight() { return height; }
            @Override public int getBackBufferWidth() { return width * density; }
            @Override public int getBackBufferHeight() { return height * density; }
            @Override public float getDeltaTime() { return HeadlessLevelHarness.STEP; }
        };
        Gdx.gl = Gdx.gl20 = gl;
        Shaders.forget();
        SoftDot.forget();
        game = new KimeriaGame();
        game.create();
        game.resize(WIDTH, HEIGHT);
    }

    @AfterEach void restore() {
        VideoFilter.set(VideoPalette.OFF, false, VideoText.OFF);
        Shaders.forget();
        SoftDot.forget();
        Gdx.audio = previousAudio;
        harness.restoreGlobals();
    }

    private Object get(String name) throws Exception {
        Field field = KimeriaGame.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(game);
    }

    private void call(String name) throws Exception {
        Method method = KimeriaGame.class.getDeclaredMethod(name);
        method.setAccessible(true);
        method.invoke(game);
    }

    private void play() throws Exception {
        Class<?> data = Class.forName(KimeriaGame.class.getName() + "$StartData");
        Constructor<?> make = data.getDeclaredConstructor(int.class, int.class, boolean.class);
        make.setAccessible(true);
        Method start = KimeriaGame.class.getDeclaredMethod("startGame", data);
        start.setAccessible(true);
        start.invoke(game, make.newInstance(LEVEL, 0, false));
        call("loadLevel");
        call("beginLevelPlay");
        game.render();
        assertEquals("PLAYING", get("uiState").toString());
    }

    /** Draws one frame; true for each pass that used its shader: {scene, text}. */
    private boolean[] frame() {
        int scene = gl.draws(SCENE), text = gl.draws(TEXT);
        game.render();
        return new boolean[]{gl.draws(SCENE) > scene, gl.draws(TEXT) > text};
    }

    private void assertPasses(String where) {
        VideoFilter.set(VideoPalette.OFF, false, VideoText.FULL);
        assertArrayEquals(new boolean[]{false, false}, frame(), where + ": the default picture takes no pass");
        VideoFilter.set(VideoPalette.CGA_1, false, VideoText.OFF);
        assertArrayEquals(new boolean[]{true, false}, frame(), where + ": a palette filters the scene only");
        VideoFilter.set(VideoPalette.OFF, true, VideoText.OFF);
        assertArrayEquals(new boolean[]{true, false}, frame(), where + ": the CRT look filters the scene only");
        VideoFilter.set(VideoPalette.COLOURS_16, true, VideoText.LIGHT);
        assertArrayEquals(new boolean[]{true, true}, frame(), where + ": the text filter takes the text too");
        VideoFilter.set(VideoPalette.OFF, false, VideoText.OFF);
        assertArrayEquals(new boolean[]{false, false}, frame(), where + ": switched off, nothing stays bound");
    }

    @Test void theModesReachTheMenuAndTheLevel() throws Exception {
        assertEquals("MAIN_MENU", get("uiState").toString());
        assertPasses("menu");
        play();
        assertPasses("level");
    }

    private void assertSent(String shader, boolean target, String name, String where, float... expected) {
        float[] actual = gl.sent(shader, name, target);
        assertNotNull(actual, where + ": " + name + " was not sent");
        assertArrayEquals(expected, actual, EPSILON, where + ": " + name);
    }

    private void assertPalette(String shader, boolean target, VideoPalette palette, String where) {
        assertSent(shader, target, "uCga", where, palette == VideoPalette.OFF ? 0f : 1f);
        if (palette == VideoPalette.OFF) return;
        boolean sixteen = palette == VideoPalette.COLOURS_16;
        int colours = sixteen ? SIXTEEN : FOUR;
        assertSent(shader, target, "uPalN", where, colours);
        float[] rgb = gl.sent(shader, "uPal", target);
        assertNotNull(rgb, where + ": uPal was not sent");
        assertEquals(colours * RGB, rgb.length, where + ": uPal");
        assertArrayEquals(sixteen ? DARK_BLUE : CYAN, Arrays.copyOfRange(rgb, RGB, 2 * RGB), EPSILON, where + ": uPal");
    }

    /** The scene pass of the last frame; {@code adds} is whether it was to add the mode or only be told that it adds none. */
    private void assertScene(VideoPalette palette, boolean crt, boolean adds, String where) {
        String at = where + ", scene pass";
        boolean sixteen = palette == VideoPalette.COLOURS_16;
        assertSent(SCENE, SCREEN, "uRes", at, LOGICAL_W, LOGICAL_H);
        assertSent(SCENE, SCREEN, "uPx", at, PICTURE_W, PICTURE_H);
        assertSent(SCENE, SCREEN, "uCrt", at, adds && crt ? 1f : 0f);
        assertPalette(SCENE, SCREEN, adds ? palette : VideoPalette.OFF, at);
        assertSent(SCENE, SCREEN, "uLift", at, sixteen ? LIFT_16 : LIFT_4);
        assertSent(SCENE, SCREEN, "uDither", at, sixteen ? DITHER_16 : DITHER_4);
        assertSent(SCENE, SCREEN, "uScan", at, SCAN_DEPTH);
        assertSent(SCENE, SCREEN, "uScanRows", at, PICTURE_SCALE);
        assertSent(SCENE, SCREEN, "uScanShift", at, SCAN_SHIFT);
        assertSent(SCENE, SCREEN, "uMask", at, MASK);
        assertSent(SCENE, SCREEN, "uBleed", at, BLEED);
        assertSent(SCENE, SCREEN, "uVig", at, VIGNETTE);
    }

    /** A text pass of the last frame, on the screen or in the buffer, whose picture starts {@code originY} pixels up. */
    private void assertText(boolean target, float originY, VideoPalette palette, boolean crt, VideoText text, String where) {
        String at = where + ", text pass";
        assertSent(TEXT, target, "uRes", at, LOGICAL_W, LOGICAL_H);
        assertSent(TEXT, target, "uViewOrigin", at, 0f, originY);
        assertSent(TEXT, target, "uViewScale", at, PICTURE_SCALE);
        assertSent(TEXT, target, "uCrt", at, crt ? 1f : 0f);
        assertPalette(TEXT, target, palette, at);
        assertSent(TEXT, target, "uLift", at, palette == VideoPalette.COLOURS_16 ? LIFT_16 : LIFT_4);
        assertSent(TEXT, target, "uScan", at, SCAN_DEPTH);
        assertSent(TEXT, target, "uScanRows", at, PICTURE_SCALE);
        assertSent(TEXT, target, "uScanShift", at, SCAN_SHIFT);
        assertSent(TEXT, target, "uVig", at, VIGNETTE);
        assertSent(TEXT, target, "uTextLevel", at, text.ordinal());
    }

    /** Draws a frame in the mode and checks what both shaders were given in it; a paused conversation has its text in the buffer. */
    private void assertUniforms(VideoPalette palette, boolean crt, VideoText text, boolean conversation, String where) {
        VideoFilter.set(palette, crt, text);
        gl.forgetSent();
        game.render();
        String at = where + " " + palette + (crt ? " with CRT" : "");
        assertText(SCREEN, LETTERBOX, palette, crt, text, at);
        assertScene(palette, crt, !conversation, at); // a conversation took its text treatment while drawn: no mode a second time
        if (conversation) assertText(BUFFER, 0f, palette, crt, text, at);
    }

    private void assertEveryMode(boolean conversation, String where) {
        assertUniforms(VideoPalette.CGA_1, false, VideoText.LIGHT, conversation, where);
        assertUniforms(VideoPalette.OFF, true, VideoText.FULL, conversation, where);
        assertUniforms(VideoPalette.COLOURS_16, true, VideoText.MEDIUM, conversation, where);
    }

    @Test void everyFrameGivesTheShadersTheActiveMode() throws Exception {
        width = DENSE_WIDTH;
        height = DENSE_HEIGHT;
        density = DENSITY;
        game.resize(width, height);
        assertEveryMode(false, "menu");
        play();
        assertEveryMode(false, "level");
        Method open = KimeriaGame.class.getDeclaredMethod("openScriptedHealer", HealerDialogue.class);
        open.setAccessible(true);
        open.invoke(game, HealerDialogue.taleFairy(false));
        game.render();
        harness.pressed.add(Input.Keys.ESCAPE);
        game.render();
        harness.pressed.clear();
        assertEquals("PAUSED", get("uiState").toString());
        assertTrue((boolean) get("pausedHealer"));
        assertEveryMode(true, "paused conversation");
    }

    @Test void aRejectedSceneShaderCostsTheEffectAndNotTheGame() throws Exception {
        gl.reject = SCENE;
        play();
        game.togglePause();
        game.render(); // the pause glitch, every mode off
        assertEquals("PAUSED", get("uiState").toString());
        game.togglePause();
        ((Level) get("level")).queueSpawn(new RippleEffect(0, 0, 10f, 120f, 12f, 60f, 30f)); // a coin's
        game.render();
        game.render();
        assertNotNull(((Level) get("level")).activeRipple(), "the ripple frame was drawn");
        VideoFilter.set(VideoPalette.CGA_1, true, VideoText.OFF);
        game.render();
        assertEquals(0, gl.draws(SCENE));
    }
}
