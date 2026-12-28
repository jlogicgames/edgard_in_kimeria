package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Audio;
import com.badlogic.gdx.Gdx;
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
import com.badlogic.gdx.graphics.g2d.Batch;
import com.jlogicsoftware.kimeria.ui.HealerDialogue;
import com.jlogicsoftware.kimeria.ui.KimeriaArms;
import com.jlogicsoftware.kimeria.ui.Overlay;
import com.jlogicsoftware.kimeria.ui.WorldMapWalk;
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
 * Whole frames of the real {@link KimeriaGame}, from {@code create()} through {@code render()}, on a GL that draws nothing but counts
 * which shader each draw call used and keeps the uniforms it was given: the video modes (#905, D214) and their settings reach the
 * picture and the text (#926), the default frame takes neither shader, and a driver that rejects the scene shader costs the effect,
 * not the game. What the shaders draw is not tested here.
 */
class VideoRenderTest {
    /** Names only one shader declares, so each marks its own program. */
    private static final String SCENE = "uRippleCenter", TEXT = "uTextLevel";
    private static final String[] PASSES = {SCENE, TEXT};
    private int width = 1280, height = 720;
    /** forest-1: no tutorial tale opens on a run there. */
    private static final int LEVEL = 1;

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final StubGL20 gl = new StubGL20();
    private Audio previousAudio;
    private KimeriaGame game;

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
        harness.setUp(); harness.visualEffects(true);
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
            @Override public int getBackBufferWidth() { return width; }
            @Override public int getBackBufferHeight() { return height; }
            @Override public float getDeltaTime() { return HeadlessLevelHarness.STEP; }
        };
        Gdx.gl = Gdx.gl20 = gl;
        Shaders.forget();
        SoftDot.forget();
        game = new KimeriaGame();
        game.create();
        game.resize(width, height);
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

    private void set(String name, Object value) throws Exception {
        Field field = KimeriaGame.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(game, value);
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

    /** The map between two levels is part of the book's picture, its names text (D318). */
    @Test void theModesReachTheMap() throws Exception {
        play();
        Method open = KimeriaGame.class.getDeclaredMethod("openMap", int.class);
        open.setAccessible(true);
        open.invoke(game, LEVEL);
        assertEquals("MAP", get("uiState").toString());
        assertPasses("map");
        assertEquals("MAP", get("uiState").toString(), "still open for all the frames above");
    }

    /** How many full-screen and partial black panels each frame of the map lays over the picture. */
    @Test void theMapComesUpFromBlackAndClosesOnTheStop() throws Exception {
        play();
        set("levelLoadDelay", -1f); // play() loaded the level by hand: the frames below must not load it again over the map
        int[] whole = new int[1], part = new int[1];
        Assets assets = (Assets) get("assets");
        set("overlay", new Overlay(assets, 640, 360, new KimeriaArms(assets)) {
            @Override public void panel(Batch batch, float x, float y, float w, float h, float alpha) {
                if (w == 640 && h == 360) whole[0]++; else part[0]++;
                super.panel(batch, x, y, w, h, alpha);
            }
        });
        Method open = KimeriaGame.class.getDeclaredMethod("openMap", int.class);
        open.setAccessible(true);
        open.invoke(game, LEVEL);
        game.render();
        assertEquals(1, whole[0], "it comes up from black");
        for (int i = 0; i < 60; i++) game.render();
        whole[0] = part[0] = 0;
        game.render();
        assertEquals(0, whole[0] + part[0], "the open map has nothing over it");
        WorldMapWalk walk = (WorldMapWalk) get("mapWalk");
        for (int i = 0; i < 600 && !walk.waiting(); i++) game.render();
        walk.press();
        game.render();
        assertEquals("MAP", get("uiState").toString(), "still open");
        whole[0] = part[0] = 0;
        game.render();
        assertEquals(4, part[0], "four sides of the square that closes on the stop");
    }

    /** Sprites one frame puts into the scene buffer. */
    private int sceneSprites() {
        int before = gl.bufferSprites();
        game.render();
        return gl.bufferSprites() - before;
    }

    /** The leaf in flight is part of the book's picture: drawn over the scene pass it would show without the video mode. */
    @Test void aTurningLeafTakesTheModesWithTheBookUnderIt() throws Exception {
        VideoFilter.set(VideoPalette.CGA_1, true, VideoText.OFF);
        assertEquals(1, sceneSprites(), "the open book");
        Class<?> state = KimeriaGame.class.getDeclaredField("uiState").getType();
        Method open = KimeriaGame.class.getDeclaredMethod("openPage", state);
        open.setAccessible(true);
        for (Object page : state.getEnumConstants()) if (page.toString().equals("OPTIONS")) open.invoke(game, page);
        assertEquals(2, sceneSprites(), "the open book and the leaf in flight");
        for (int i = 0; i < 60; i++) game.render();
        assertEquals(1, sceneSprites(), "the book lies still again");
    }

    /** The mode settings the program of {@code pass} holds after a frame. */
    private void assertModes(String pass, boolean cga, boolean crt) {
        assertEquals(cga ? 1f : 0f, gl.uniform(pass, "uCga"), pass + " uCga");
        assertEquals(crt ? 1f : 0f, gl.uniform(pass, "uCrt"), pass + " uCrt");
    }

    /** {@code rgb}: the palette's second colour, which tells the palettes apart. */
    private void assertPalette(String pass, int colours, float... rgb) {
        assertEquals(colours, gl.uniform(pass, "uPalN"), pass + " uPalN");
        float[] palette = gl.uniformArray(pass, "uPal");
        assertNotNull(palette, pass + " uPal");
        assertArrayEquals(rgb, Arrays.copyOfRange(palette, 3, 6), 0.001f, pass + " uPal");
    }

    private void assertSettings(String where) {
        VideoFilter.set(VideoPalette.CGA_1, false, VideoText.LIGHT);
        frame();
        for (String pass : PASSES) {
            assertModes(pass, true, false);
            assertPalette(pass, 4, 1 / 3f, 1f, 1f);
        }
        assertEquals(VideoText.LIGHT.ordinal(), gl.uniform(TEXT, "uTextLevel"), where);
        VideoFilter.set(VideoPalette.COLOURS_16, true, VideoText.FULL);
        frame();
        for (String pass : PASSES) {
            assertModes(pass, true, true);
            assertPalette(pass, 16, 0f, 0f, 2 / 3f);
        }
        assertEquals(VideoText.FULL.ordinal(), gl.uniform(TEXT, "uTextLevel"), where);
        VideoFilter.set(VideoPalette.ZX_SPECTRUM, false, VideoText.LIGHT);
        frame();
        for (String pass : PASSES) {
            assertModes(pass, true, false);
            assertPalette(pass, 15, 0f, 0f, 215 / 255f);
            assertEquals(0.6f, gl.uniform(pass, "uLift"), pass + " uLift");
        }
        assertEquals(0.3f, gl.uniform(SCENE, "uDither"), "more dither dots the book's pages, less drops the forest to black (D321)");
        VideoFilter.set(VideoPalette.OFF, true, VideoText.MEDIUM);
        frame();
        for (String pass : PASSES) assertModes(pass, false, true);
        assertEquals(VideoText.MEDIUM.ordinal(), gl.uniform(TEXT, "uTextLevel"), where);
    }

    /** #926: a pass that runs its shader without its settings draws the plain picture. */
    @Test void theSettingsReachBothShaders() throws Exception {
        assertSettings("menu");
        play();
        assertSettings("level");
    }

    private void assertScanlines(int windowWidth, int windowHeight, float rows, float shift) {
        width = windowWidth;
        height = windowHeight;
        game.resize(width, height);
        frame();
        for (String pass : PASSES) {
            assertEquals(rows, gl.uniform(pass, "uScanRows"), pass + " uScanRows at " + width + "x" + height);
            assertEquals(shift, gl.uniform(pass, "uScanShift"), pass + " uScanShift at " + width + "x" + height);
        }
    }

    @Test void bothPassesTakeTheScanlinesOfTheWindow() {
        VideoFilter.set(VideoPalette.OFF, true, VideoText.MEDIUM);
        assertScanlines(1280, 720, 2f, 0f);      // scale 2
        assertScanlines(1920, 1080, 3f, 0.5f);   // scale 3
        assertScanlines(1171, 659, 2f, 0f);      // scale 1.83
        assertScanlines(2400, 1350, 4f, 0.5f);   // scale 3.75
        assertScanlines(1920, 1300, 3f, 0.5f);   // scale 3, bars above and below
    }

    /** The conversation takes its text treatment while it is drawn into the buffer; the scene pass over it adds no mode again. */
    @Test void aPausedConversationTakesTheTextFilterAndNothingTwice() throws Exception {
        play();
        Method open = KimeriaGame.class.getDeclaredMethod("openScriptedHealer", HealerDialogue.class);
        open.setAccessible(true);
        open.invoke(game, HealerDialogue.firstDeath());
        set("pausedHealer", true);
        Field state = KimeriaGame.class.getDeclaredField("uiState");
        for (Object value : state.getType().getEnumConstants()) if (value.toString().equals("PAUSED")) set("uiState", value);
        VideoFilter.set(VideoPalette.CGA_1, true, VideoText.FULL);
        int text = gl.bufferDraws(TEXT);
        assertArrayEquals(new boolean[]{true, true}, frame());
        assertEquals("PAUSED", get("uiState").toString());
        assertTrue(gl.bufferDraws(TEXT) > text, "the conversation is drawn through the text filter");
        assertModes(TEXT, true, true);
        assertModes(SCENE, false, false);
    }

    /** #1167: the game hands the tablet piece's wave, guarded, to the scene pass with the modes off and on. */
    @Test void theWaveOfTheTabletPieceReachesTheSceneShader() throws Exception {
        play();
        ((Level) get("level")).queueSpawn(new RippleEffect(320, 180, Level.PIECE_RIPPLE_SECONDS, Level.PIECE_RIPPLE_RADIUS,
            Level.PIECE_RIPPLE_STRENGTH, Level.PIECE_RIPPLE_FREQUENCY, Level.PIECE_RIPPLE_DECAY).guarded());
        game.render();
        for (boolean modes : new boolean[]{false, true}) {
            if (modes) VideoFilter.set(VideoPalette.CGA_1, true, VideoText.OFF);
            int scene = gl.draws(SCENE);
            game.render();
            assertTrue(gl.draws(SCENE) > scene, "the wave's frame is drawn by the scene pass");
            assertTrue(gl.uniform(SCENE, "uRippleStrength") > 0f);
            assertEquals(Level.PIECE_RIPPLE_RADIUS / 640f, gl.uniform(SCENE, "uRippleMaxRadius"), 1e-5f);
            assertTrue(gl.uniform(SCENE, "uRippleGuard") > 0f);
        }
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
