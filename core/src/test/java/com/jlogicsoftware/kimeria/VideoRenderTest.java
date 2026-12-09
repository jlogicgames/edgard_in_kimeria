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

import static org.junit.jupiter.api.Assertions.*;

/**
 * Whole frames of the real {@link KimeriaGame}, from {@code create()} through {@code render()}, on a GL that draws nothing but counts
 * which shader each draw call used: the video modes (#905, D214) reach the picture and the text, the default frame takes neither
 * shader, and a driver that rejects the scene shader costs the effect, not the game. What the shaders draw is not tested here.
 */
class VideoRenderTest {
    /** Names only one shader declares, so each marks its own program. */
    private static final String SCENE = "uRippleCenter", TEXT = "uTextLevel";
    private static final int WIDTH = 1280, HEIGHT = 720;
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
            @Override public int getWidth() { return WIDTH; }
            @Override public int getHeight() { return HEIGHT; }
            @Override public int getBackBufferWidth() { return WIDTH; }
            @Override public int getBackBufferHeight() { return HEIGHT; }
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
